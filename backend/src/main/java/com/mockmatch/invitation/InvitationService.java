package com.mockmatch.invitation;

import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.InvitationDtos.CreateInvitationRequest;
import com.mockmatch.invitation.InvitationDtos.InvitationView;
import com.mockmatch.matching.MatchingService;
import com.mockmatch.matching.filter.MatchContext;
import com.mockmatch.user.User;
import com.mockmatch.user.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Invitation workflow. The service enforces rules that involve <i>several</i> records (availability,
 * double booking, superseding other invitations); the state objects enforce rules about a single
 * invitation (who may do what, in which status).
 */
@Service
public class InvitationService {
    private final InvitationRepository invitations;
    private final UserRepository users;
    private final MatchingService matching;
    private final MeetingLinkValidator linkValidator;
    private final Clock clock;

    public InvitationService(InvitationRepository invitations, UserRepository users, MatchingService matching,
                             MeetingLinkValidator linkValidator, Clock clock) {
        this.invitations = invitations;
        this.users = users;
        this.matching = matching;
        this.linkValidator = linkValidator;
        this.clock = clock;
    }

    @Transactional
    public InvitationView create(Long senderId, CreateInvitationRequest req) {
        Instant now = Instant.now(clock);
        User sender = user(senderId);
        User receiver = user(req.receiverId());
        if (!req.start().isAfter(now)) {
            throw ApiException.badRequest("Choose a time slot in the future");
        }
        // Re-run the same eligibility chain the recommendation page used.
        MatchContext ctx = matching.evaluate(sender, receiver, req.topic());
        if (ctx.rejection() != null) {
            throw ApiException.conflict(ctx.rejection());
        }
        if (!ctx.commonFreeSlots().contains(req.start())) {
            throw ApiException.conflict("That time is no longer free for both of you. Refresh your recommendations.");
        }
        if (invitations.existsBySenderIdAndReceiverIdAndStartTimeAndStatus(senderId, receiver.getId(), req.start(),
                InvitationStatus.PENDING)) {
            throw ApiException.conflict("You already invited " + receiver.getDisplayName() + " for this time");
        }
        Invitation invitation;
        try {
            invitation = Invitation.builder()
                    .from(sender)
                    .to(receiver)
                    .topic(req.topic())
                    .startingAt(req.start())
                    .message(req.message())
                    .createdAt(now)
                    .build();
        } catch (IllegalArgumentException | NullPointerException e) {
            throw ApiException.badRequest(e.getMessage());
        }
        return InvitationView.forViewer(invitations.save(invitation), senderId);
    }

    @Transactional
    public InvitationView accept(Long actorId, Long invitationId) {
        Instant now = Instant.now(clock);
        Invitation inv = invitation(invitationId);
        if (inv.advanceClock(now)) {
            throw ApiException.conflict("This invitation expired before it was accepted");
        }
        List<Long> people = List.of(inv.getSender().getId(), inv.getReceiver().getId());
        // No one may hold two confirmed sessions that overlap.
        invitations.findOverlapping(InvitationStatus.CONFIRMED, people, inv.getStartTime(), inv.getEndTime())
                .stream()
                .filter(other -> !other.getId().equals(inv.getId()))
                .findFirst()
                .ifPresent(other -> {
                    User busy = other.isParticipant(inv.getSender().getId()) ? inv.getSender() : inv.getReceiver();
                    throw ApiException.conflict(busy.getDisplayName()
                            + " already has a confirmed session at this time");
                });

        inv.accept(actorId, now);

        // Other pending invitations involving either person in this slot can no longer happen.
        for (Invitation other : invitations.findOverlapping(InvitationStatus.PENDING, people,
                inv.getStartTime(), inv.getEndTime())) {
            if (!other.getId().equals(inv.getId())) {
                other.cancel(null, "Time slot taken by another confirmed session", now);
            }
        }
        return InvitationView.forViewer(inv, actorId);
    }

    @Transactional
    public InvitationView decline(Long actorId, Long invitationId, String reason) {
        Instant now = Instant.now(clock);
        Invitation inv = invitation(invitationId);
        inv.advanceClock(now);
        inv.decline(actorId, reason, now);
        return InvitationView.forViewer(inv, actorId);
    }

    @Transactional
    public InvitationView cancel(Long actorId, Long invitationId, String reason) {
        Instant now = Instant.now(clock);
        Invitation inv = invitation(invitationId);
        inv.advanceClock(now);
        inv.cancel(actorId, reason, now);
        return InvitationView.forViewer(inv, actorId);
    }

    @Transactional
    public InvitationView updateMeetingLink(Long actorId, Long invitationId, String link) {
        Instant now = Instant.now(clock);
        Invitation inv = invitation(invitationId);
        inv.advanceClock(now);
        inv.updateMeetingLink(actorId, linkValidator.validate(link), now);
        return InvitationView.forViewer(inv, actorId);
    }

    @Transactional
    public List<InvitationView> listMine(Long userId, String box) {
        refreshTimeBasedStatuses();
        String b = box == null ? "all" : box.toLowerCase(Locale.ROOT);
        List<Invitation> list = switch (b) {
            case "sent" -> invitations.findBySenderIdOrderByCreatedAtDesc(userId);
            case "received" -> invitations.findByReceiverIdOrderByCreatedAtDesc(userId);
            case "all" -> invitations.findAllByOrderByCreatedAtDesc().stream()
                    .filter(i -> i.isParticipant(userId)).toList();
            default -> throw ApiException.badRequest("box must be all, sent or received");
        };
        return list.stream().map(i -> InvitationView.forViewer(i, userId)).toList();
    }

    @Transactional
    public List<InvitationView> listAll() {
        refreshTimeBasedStatuses();
        return invitations.findAllByOrderByCreatedAtDesc().stream()
                .map(i -> InvitationView.forViewer(i, null)).toList();
    }

    /** PENDING past its start -> EXPIRED; CONFIRMED past its end -> COMPLETED. Also runs every minute. */
    @Scheduled(fixedDelayString = "PT1M")
    @Transactional
    public int refreshTimeBasedStatuses() {
        Instant now = Instant.now(clock);
        int changed = 0;
        for (Invitation i : invitations.findByStatusAndStartTimeLessThanEqual(InvitationStatus.PENDING, now)) {
            changed += i.advanceClock(now) ? 1 : 0;
        }
        for (Invitation i : invitations.findByStatusAndEndTimeLessThanEqual(InvitationStatus.CONFIRMED, now)) {
            changed += i.advanceClock(now) ? 1 : 0;
        }
        return changed;
    }

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    private Invitation invitation(Long id) {
        return invitations.findById(id).orElseThrow(() -> ApiException.notFound("Invitation not found"));
    }
}
