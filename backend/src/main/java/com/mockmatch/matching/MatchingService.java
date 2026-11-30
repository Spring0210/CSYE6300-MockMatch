package com.mockmatch.matching;

import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.InvitationRepository;
import com.mockmatch.invitation.InvitationStatus;
import com.mockmatch.matching.filter.EligibilityChain;
import com.mockmatch.matching.filter.MatchContext;
import com.mockmatch.matching.strategy.RankingStrategy;
import com.mockmatch.profile.AvailabilityRepository;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;
import com.mockmatch.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MatchingService {
    private final UserRepository users;
    private final AvailabilityRepository slots;
    private final InvitationRepository invitations;
    private final EligibilityChain chain;
    private final Map<String, RankingStrategy> strategies = new LinkedHashMap<>();
    private final Clock clock;

    public MatchingService(UserRepository users, AvailabilityRepository slots, InvitationRepository invitations,
                           EligibilityChain chain, List<RankingStrategy> strategyBeans, Clock clock) {
        this.users = users;
        this.slots = slots;
        this.invitations = invitations;
        this.chain = chain;
        this.clock = clock;
        strategyBeans.forEach(s -> strategies.put(s.key(), s));
    }

    public record StrategyInfo(String key, String label, String description) {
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

    /** Runs the eligibility chain for one pair (also used to validate new invitations). */
    public MatchContext evaluate(User requester, User candidate, Topic topic) {
        MatchContext ctx = new MatchContext(requester, candidate, topic,
                snapshot(List.of(requester.getId(), candidate.getId())));
        chain.isEligible(ctx);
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
        Set<String> pendingKeys = pendingInvitationKeys(me.getId());

        List<Recommendation> result = new ArrayList<>();
        for (User candidate : everyone) {
            MatchContext ctx = new MatchContext(me, candidate, wanted, schedule);
            if (!chain.isEligible(ctx)) {
                continue;
            }
            List<Instant> common = ctx.commonFreeSlots();
            List<Instant> invited = common.stream()
                    .filter(t -> pendingKeys.contains(key(candidate.getId(), t)))
                    .toList();
            result.add(new Recommendation(candidate.getId(), candidate.getDisplayName(), candidate.getTimezone(),
                    candidate.getCanCoach(), candidate.getWantsToPractice(), common, invited,
                    common.get(0), common.size(), reason(ctx)));
        }
        result.sort(strategy.comparator());

        String hint = null;
        if (me.getCanCoach().isEmpty()) {
            hint = "Choose a topic you can coach on your profile so you can take turns interviewing.";
        } else if (schedule.slotsOf(me.getId()).isEmpty()) {
            hint = "Add some free time slots on your profile to get recommendations.";
        } else if (result.isEmpty()) {
            hint = "No partner matches both your topics and a shared free hour yet. Check your topics and availability.";
        }
        return new RecommendationResult(wanted, strategy.key(), strategies(), result, hint);
    }

    private Set<String> pendingInvitationKeys(Long senderId) {
        return invitations.findBySenderIdOrderByCreatedAtDesc(senderId).stream()
                .filter(i -> i.getStatus() == InvitationStatus.PENDING)
                .map(i -> key(i.getReceiver().getId(), i.getStartTime()))
                .collect(Collectors.toSet());
    }

    private static String key(Long partnerId, Instant slot) {
        return partnerId + "@" + slot;
    }

    private static String reason(MatchContext ctx) {
        String returnTopics = ctx.topicsToCoachInReturn().stream().map(Topic::name).collect(Collectors.joining(" or "));
        int count = ctx.commonFreeSlots().size();
        return "Can coach you on " + ctx.topic() + " · You can coach them on " + returnTopics
                + " · " + count + " common free slot" + (count == 1 ? "" : "s");
    }
}
