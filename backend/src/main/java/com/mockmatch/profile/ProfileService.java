package com.mockmatch.profile;

import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationRepository;
import com.mockmatch.invitation.InvitationStatus;
import com.mockmatch.notification.InvitationEventPublisher;
import com.mockmatch.profile.ProfileDtos.SlotView;
import com.mockmatch.profile.ProfileDtos.UpdateProfileRequest;
import com.mockmatch.user.User;
import com.mockmatch.user.UserRepository;
import com.mockmatch.user.UserView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** "What I want to practise, what I can coach, when I am free." */
@Service
public class ProfileService {
    /** Users may add availability up to this far ahead. */
    private static final long MAX_DAYS_AHEAD = 60;

    private final UserRepository users;
    private final AvailabilityRepository slots;
    private final InvitationRepository invitations;
    private final InvitationEventPublisher events;
    private final Clock clock;

    public ProfileService(UserRepository users, AvailabilityRepository slots,
                          InvitationRepository invitations, InvitationEventPublisher events, Clock clock) {
        this.users = users;
        this.slots = slots;
        this.invitations = invitations;
        this.events = events;
        this.clock = clock;
    }

    public User load(Long userId) {
        return users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    @Transactional(readOnly = true)
    public UserView me(Long userId) {
        return UserView.of(load(userId));
    }

    @Transactional
    public UserView update(Long userId, UpdateProfileRequest req) {
        User user = load(userId);
        if (req.timezone() != null && !req.timezone().isBlank()) {
            try {
                ZoneId.of(req.timezone().trim());
            } catch (Exception e) {
                throw ApiException.badRequest("Unknown time zone: " + req.timezone());
            }
        }
        if (req.bio() != null && req.bio().trim().length() > User.MAX_BIO) {
            throw ApiException.badRequest("Bio must be at most " + User.MAX_BIO + " characters");
        }
        if (req.targetRoles() != null && req.targetRoles().trim().length() > User.MAX_TARGET_ROLES) {
            throw ApiException.badRequest("Target roles must be at most " + User.MAX_TARGET_ROLES + " characters");
        }
        user.updateProfile(req.displayName(), req.timezone(), req.wantsToPractice(), req.canCoach());
        user.updateAbout(req.bio(), req.experienceLevel(), req.targetRoles());
        return UserView.of(user);
    }

    @Transactional(readOnly = true)
    public List<SlotView> listSlots(Long userId) {
        Instant now = Instant.now(clock);
        List<Invitation> confirmed = invitations.findActiveFor(InvitationStatus.CONFIRMED, List.of(userId), now);
        return slots.findByUserIdAndStartTimeAfterOrderByStartTimeAsc(userId, now.minus(Invitation.SESSION_LENGTH))
                .stream()
                .map(s -> new SlotView(s.getId(), s.getStartTime(), s.getEndTime(),
                        confirmed.stream().anyMatch(i -> i.overlaps(s.getStartTime(), s.getEndTime()))))
                .toList();
    }

    @Transactional
    public SlotView addSlot(Long userId, Instant start) {
        Instant now = Instant.now(clock);
        Instant normalized = start.truncatedTo(ChronoUnit.MINUTES);
        if (!normalized.isAfter(now)) {
            throw ApiException.badRequest("Choose a time in the future");
        }
        if (normalized.isAfter(now.plus(MAX_DAYS_AHEAD, ChronoUnit.DAYS))) {
            throw ApiException.badRequest("You can add availability up to " + MAX_DAYS_AHEAD + " days ahead");
        }
        if (slots.existsByUserIdAndStartTime(userId, normalized)) {
            throw ApiException.conflict("You already added this time slot");
        }
        AvailabilitySlot slot = slots.save(new AvailabilitySlot(load(userId), normalized));
        return new SlotView(slot.getId(), slot.getStartTime(), slot.getEndTime(), false);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteSlot(Long userId, Long slotId) {
        users.lockSchedule(userId);
        AvailabilitySlot slot = slots.findById(slotId)
                .filter(s -> s.getUser().getId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Time slot not found"));
        boolean booked = !invitations.findOverlapping(InvitationStatus.CONFIRMED, List.of(userId),
                slot.getStartTime(), slot.getEndTime()).isEmpty();
        if (booked) {
            throw ApiException.conflict("A confirmed session uses this slot. Cancel the session first.");
        }
        Instant now = Instant.now(clock);
        for (Invitation pending : invitations.findForUserAt(userId, slot.getStartTime(), InvitationStatus.PENDING)) {
            pending.cancel(null, Invitation.AVAILABILITY_REMOVED, now);
            events.publishAll(pending);
        }
        slots.delete(slot);
    }
}
