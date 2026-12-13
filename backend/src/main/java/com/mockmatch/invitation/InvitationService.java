package com.mockmatch.invitation;

import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.InvitationDtos.CreateInvitationRequest;
import com.mockmatch.invitation.InvitationDtos.InvitationView;
import com.mockmatch.matching.MatchingService;
import com.mockmatch.matching.eligibility.MatchContext;
import com.mockmatch.notification.InvitationEventPublisher;
import com.mockmatch.profile.AvailabilityRepository;
import com.mockmatch.user.User;
import com.mockmatch.user.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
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
    private final AvailabilityRepository slots;
    private final MatchingService matching;
    private final MeetingLinkValidator linkValidator;
    private final InvitationEventPublisher events;
    private final Clock clock;

    public InvitationService(InvitationRepository invitations, UserRepository users, AvailabilityRepository slots,
                             MatchingService matching, MeetingLinkValidator linkValidator,
                             InvitationEventPublisher events, Clock clock) {
        this.invitations = invitations;
        this.users = users;
        this.slots = slots;
        this.matching = matching;
        this.linkValidator = linkValidator;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InvitationView create(Long senderId, CreateInvitationRequest req) {
        users.lockSchedules(senderId, req.receiverId());
        Instant now = Instant.now(clock);
        User sender = user(senderId);
        User receiver = user(req.receiverId());
        if (!req.start().isAfter(now)) {
            throw ApiException.badRequest("Choose a time slot in the future");
        }
        // Recheck eligibility against current profiles and bookings.
        MatchContext ctx = matching.evaluate(sender, receiver, req.topic());
        if (ctx.rejection() != null) {
            throw ApiException.conflict(ctx.rejection());
        }
        if (!ctx.commonFreeSlots().contains(req.start())) {
            throw ApiException.conflict("That time is no longer free for both of you. Refresh your recommendations.");
        }
        if (invitations.existsBetweenAt(senderId, receiver.getId(), req.start(), InvitationStatus.PENDING)) {
            throw ApiException.conflict("There is already a pending invitation between you for this time.");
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
        Invitation saved = invitations.save(invitation);
        events.publishAll(saved);
        return InvitationView.forViewer(saved, senderId);
    }

    /** A time-based expiry or a lost slot is a persisted outcome even though accept returns HTTP 409. */
    private static final class ClosedInvitationException extends ApiException {
        private ClosedInvitationException(String message) {
            super(HttpStatus.CONFLICT, message);
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, noRollbackFor = ClosedInvitationException.class)
    public InvitationView accept(Long actorId, Long invitationId) {
        var participants = invitations.findParticipants(invitationId)
                .orElseThrow(() -> ApiException.notFound("Invitation not found"));
        if (!actorId.equals(participants.getSenderId()) && !actorId.equals(participants.getReceiverId())) {
            throw ApiException.forbidden("Only the participants can access this invitation");
        }
        users.lockSchedules(participants.getSenderId(), participants.getReceiverId());
        Instant now = Instant.now(clock);
        Invitation inv = invitation(invitationId);
        if (inv.isReceiver(actorId) && inv.getStatus() == InvitationStatus.CANCELLED
                && Invitation.AVAILABILITY_REMOVED.equals(inv.getStatusNote())) {
            throw ApiException.conflict(Invitation.AVAILABILITY_REMOVED + ". This invitation was cancelled.");
        }
        if (inv.advanceClock(now)) {
            events.publishAll(inv);
            throw new ClosedInvitationException("This invitation expired before it was accepted");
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

        if (inv.getStatus() == InvitationStatus.PENDING && inv.isReceiver(actorId)
                && (!slots.existsByUserIdAndStartTime(participants.getSenderId(), inv.getStartTime())
                 || !slots.existsByUserIdAndStartTime(participants.getReceiverId(), inv.getStartTime()))) {
            inv.cancel(null, Invitation.AVAILABILITY_REMOVED, now);
            events.publishAll(inv);
            throw new ClosedInvitationException(Invitation.AVAILABILITY_REMOVED + ". This invitation was cancelled.");
        }
        inv.accept(actorId, now);
        // Late confirmations can start before the scheduler's next tick.
        inv.remindIfDue(now);
        events.publishAll(inv);

        // Other pending invitations involving either person in this slot can no longer happen.
        for (Invitation other : invitations.findOverlapping(InvitationStatus.PENDING, people,
                inv.getStartTime(), inv.getEndTime())) {
            if (!other.getId().equals(inv.getId())) {
                other.cancel(null, "Time slot taken by another confirmed session", now);
                events.publishAll(other);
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
        events.publishAll(inv);
        return InvitationView.forViewer(inv, actorId);
    }

    @Transactional
    public InvitationView cancel(Long actorId, Long invitationId, String reason) {
        Instant now = Instant.now(clock);
        Invitation inv = invitation(invitationId);
        inv.advanceClock(now);
        inv.cancel(actorId, reason, now);
        events.publishAll(inv);
        return InvitationView.forViewer(inv, actorId);
    }

    @Transactional
    public InvitationView updateMeetingLink(Long actorId, Long invitationId, String link) {
        Instant now = Instant.now(clock);
        Invitation inv = invitation(invitationId);
        inv.advanceClock(now);
        inv.updateMeetingLink(actorId, linkValidator.validate(link), now);
        events.publishAll(inv);
        return InvitationView.forViewer(inv, actorId);
    }

    @Transactional
    public InvitationView leaveFeedback(Long actorId, Long invitationId, String text, Integer rating) {
        Instant now = Instant.now(clock);
        Invitation inv = invitation(invitationId);
        inv.advanceClock(now);
        events.publishAll(inv);
        inv.leaveFeedback(actorId, text.trim(), rating, now);
        events.publishAll(inv);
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

    /** Pick up confirmed sessions entering their final hour, including after a restart. */
    @Scheduled(fixedDelayString = "PT1M")
    @Transactional
    public void sendDueReminders() {
        Instant now = clock.instant();
        for (Invitation inv : invitations.findDueReminders(now, now.plus(Invitation.REMINDER_LEAD_TIME))) {
            inv.remindIfDue(now);
            events.publishAll(inv);
        }
    }

    /** PENDING past its start -> EXPIRED; CONFIRMED past its end -> COMPLETED. Also runs every minute. */
    @Scheduled(fixedDelayString = "PT1M")
    @Transactional
    public int refreshTimeBasedStatuses() {
        Instant now = Instant.now(clock);
        int changed = 0;
        for (Invitation i : invitations.findByStatusAndStartTimeLessThanEqual(InvitationStatus.PENDING, now)) {
            changed += advance(i, now);
        }
        for (Invitation i : invitations.findByStatusAndEndTimeLessThanEqual(InvitationStatus.CONFIRMED, now)) {
            changed += advance(i, now);
        }
        return changed;
    }

    private int advance(Invitation i, Instant now) {
        boolean changed = i.advanceClock(now);
        events.publishAll(i);
        return changed ? 1 : 0;
    }

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    private Invitation invitation(Long id) {
        return invitations.findById(id).orElseThrow(() -> ApiException.notFound("Invitation not found"));
    }
}
