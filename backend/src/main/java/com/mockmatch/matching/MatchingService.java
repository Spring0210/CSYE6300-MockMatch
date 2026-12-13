package com.mockmatch.matching;

import com.mockmatch.block.UserBlockRepository;
import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationRepository;
import com.mockmatch.invitation.InvitationStatus;
import com.mockmatch.invitation.SessionFeedbackRepository;
import com.mockmatch.invitation.SessionFeedbackRepository.RatingSummary;
import com.mockmatch.matching.eligibility.MatchContext;
import com.mockmatch.matching.eligibility.PartnerEligibility;
import com.mockmatch.matching.strategy.RankingStrategy;
import com.mockmatch.profile.AvailabilityRepository;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;
import com.mockmatch.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class MatchingService {
    private final UserRepository users;
    private final AvailabilityRepository slots;
    private final InvitationRepository invitations;
    private final SessionFeedbackRepository feedback;
    private final PartnerEligibility eligibility;
    private final UserBlockRepository blocks;
    private final Map<String, RankingStrategy> strategies = new LinkedHashMap<>();
    private final Clock clock;

    public MatchingService(UserRepository users, AvailabilityRepository slots, InvitationRepository invitations,
                           PartnerEligibility eligibility, UserBlockRepository blocks,
                           SessionFeedbackRepository feedback, List<RankingStrategy> strategyBeans, Clock clock) {
        this.users = users;
        this.blocks = blocks;
        this.slots = slots;
        this.invitations = invitations;
        this.feedback = feedback;
        this.eligibility = eligibility;
        this.clock = clock;
        strategyBeans.forEach(s -> strategies.put(s.key(), s));
    }

    public record StrategyInfo(String key, String label, String description) {
    }

    private record PartnerSlot(Long partnerId, Instant start) {
    }

    public record RecommendationResult(Topic topic, String strategy, List<StrategyInfo> strategies,
                                       List<Recommendation> partners, String hint) {
    }

    public List<StrategyInfo> strategies() {
        return strategies.values().stream().map(s -> new StrategyInfo(s.key(), s.label(), s.description())).toList();
    }

    public RankingStrategy strategy(String key) {
        if (key == null || key.isBlank()) {
            return strategies.values().iterator().next();
        }
        RankingStrategy s = strategies.get(key);
        if (s == null) {
            throw ApiException.badRequest("Unknown strategy '" + key + "'. Use one of " + strategies.keySet());
        }
        return s;
    }

    /** Loads every user's future availability and confirmed sessions once. */
    public ScheduleSnapshot snapshot(List<Long> userIds) {
        Instant now = Instant.now(clock);
        return new ScheduleSnapshot(slots.findByUserIdInAndStartTimeAfter(userIds, now),
                invitations.findActiveFor(InvitationStatus.CONFIRMED, userIds, now));
    }

    /** Applies the same decorated criteria when someone invites a recommended partner. */
    public MatchContext evaluate(User requester, User candidate, Topic topic) {
        MatchContext ctx = new MatchContext(requester, candidate, topic,
                snapshot(List.of(requester.getId(), candidate.getId())),
                blocks.partnerIdsBlockedWith(requester.getId()));
        eligibility.evaluate(ctx);
        return ctx;
    }

    @Transactional(readOnly = true)
    public RecommendationResult recommend(Long requesterId, Topic topic, String strategyKey) {
        User me = users.findById(requesterId).orElseThrow(() -> ApiException.notFound("User not found"));
        if (me.isAdmin()) {
            throw ApiException.forbidden("Administrator accounts do not get practice recommendations");
        }
        Topic wanted = topic != null ? topic
                : me.getWantsToPractice().stream().findFirst()
                  .orElseThrow(() -> ApiException.badRequest("Choose what you want to practise on your profile first"));
        RankingStrategy strategy = strategy(strategyKey);

        List<User> everyone = users.findAll();
        ScheduleSnapshot schedule = snapshot(everyone.stream().map(User::getId).toList());
        Set<PartnerSlot> sent = new HashSet<>();
        Map<PartnerSlot, Long> received = new HashMap<>();
        for (Invitation pending : invitations.findActiveFor(InvitationStatus.PENDING, List.of(requesterId), Instant.now(clock))) {
            if (pending.isSender(requesterId)) {
                sent.add(new PartnerSlot(pending.getReceiver().getId(), pending.getStartTime()));
            } else {
                PartnerSlot slot = new PartnerSlot(pending.getSender().getId(), pending.getStartTime());
                received.merge(slot, pending.getId(), Long::min);
            }
        }

        Set<Long> blocked = blocks.partnerIdsBlockedWith(requesterId);
        Map<Long, RatingSummary> ratings = new HashMap<>();
        feedback.ratingsByRecipient().forEach(r -> ratings.put(r.getRecipientId(), r));
        List<Recommendation> result = new ArrayList<>();
        for (User candidate : everyone) {
            MatchContext ctx = new MatchContext(me, candidate, wanted, schedule, blocked);
            if (!eligibility.evaluate(ctx)) {
                continue;
            }
            List<Instant> common = ctx.commonFreeSlots();
            List<Instant> invited = new ArrayList<>();
            List<Recommendation.ReceivedInvitation> incoming = new ArrayList<>();
            for (Instant start : common) {
                PartnerSlot slot = new PartnerSlot(candidate.getId(), start);
                if (sent.contains(slot)) {
                    invited.add(start);
                }
                Long receivedId = received.get(slot);
                if (receivedId != null) {
                    incoming.add(new Recommendation.ReceivedInvitation(start, receivedId));
                }
            }
            RatingSummary rating = ratings.get(candidate.getId());
            result.add(new Recommendation(candidate.getId(), candidate.getDisplayName(), candidate.getTimezone(),
                    candidate.getCanCoach(), candidate.getWantsToPractice(), common, invited,
                    common.get(0), common.size(), reason(ctx), incoming,
                    candidate.getBio(), candidate.getExperienceLevel(), candidate.getTargetRoles(),
                    timezoneGapMinutes(me, candidate, common.get(0)),
                    rating == null ? null : rating.getAverageRating(), rating == null ? 0 : rating.getRatingCount()));
        }
        result.sort(strategy.comparator());

        String hint = null;
        if (schedule.slotsOf(me.getId()).isEmpty()) {
            hint = "Add some free time slots on your profile to get recommendations.";
        } else if (result.isEmpty()) {
            hint = "No one shares a free hour with you for this topic or a coaching exchange yet.";
        }
        return new RecommendationResult(wanted, strategy.key(), strategies(), result, hint);
    }

    /** Absolute difference of the two users' UTC offsets at {@code at}; an unknown zone counts as UTC. */
    static int timezoneGapMinutes(User a, User b, Instant at) {
        int seconds = Math.abs(offsetSeconds(a.getTimezone(), at) - offsetSeconds(b.getTimezone(), at));
        return seconds / 60;
    }

    private static int offsetSeconds(String zone, Instant at) {
        try {
            return ZoneId.of(zone).getRules().getOffset(at).getTotalSeconds();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static String reason(MatchContext ctx) {
        int count = ctx.commonFreeSlots().size();
        return ctx.topicMatchReason() + " · " + count + " common free slot" + (count == 1 ? "" : "s");
    }
}
