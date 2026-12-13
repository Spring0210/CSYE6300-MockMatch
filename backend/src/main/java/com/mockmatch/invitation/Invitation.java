package com.mockmatch.invitation;

import com.mockmatch.invitation.state.InvitationState;
import com.mockmatch.invitation.state.InvitationStates;
import com.mockmatch.notification.InvitationEvent;
import com.mockmatch.notification.InvitationEventType;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * A practice-session invitation. The sender practises {@link #topic}; the receiver acts as the
 * interviewer. Once confirmed the same record represents the scheduled session.
 *
 * <p><b>State pattern (context).</b> Every lifecycle action is delegated to the state object that
 * matches the current {@link InvitationStatus}; the states decide what is legal and what comes next.</p>
 *
 * <p><b>Builder pattern.</b> New invitations can only be created through {@link #builder()}.</p>
 *
 * <p><b>Observer pattern (event source).</b> Every change is recorded as a pending event; services
 * hand the invitation to {@code InvitationEventPublisher.publishAll} after each operation, so no
 * code path that changes an invitation can forget to tell the observers.</p>
 */
@Entity
@Table(name = "invitations", indexes = {
        @Index(name = "idx_inv_sender", columnList = "sender_id"),
        @Index(name = "idx_inv_receiver", columnList = "receiver_id"),
        @Index(name = "idx_inv_status_start", columnList = "status,startTime")})
public class Invitation {
    public static final Duration SESSION_LENGTH = Duration.ofMinutes(60);
    public static final Duration REMINDER_LEAD_TIME = Duration.ofHours(1);
    public static final String AVAILABILITY_REMOVED = "A participant removed availability for this time";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "sender_id")
    private User sender;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "receiver_id")
    private User receiver;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Topic topic;

    @Column(nullable = false)
    private Instant startTime;

    @Column(nullable = false)
    private Instant endTime;

    @Column(length = 500)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvitationStatus status;

    @Column(length = 500)
    private String meetingLink;

    /** Why the invitation reached its current state, e.g. a decline or cancellation reason. */
    @Column(length = 255)
    private String statusNote;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    /** Committed with the two inbox messages and audit entry, including across restarts. */
    private Instant reminderSentAt;

    /** Optimistic locking: two people acting on the same invitation at once cannot both win. */
    @Version
    private Long version;

    /** Written feedback, at most one per participant; only a COMPLETED session accepts it. */
    @OneToMany(mappedBy = "invitation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SessionFeedback> feedback = new ArrayList<>();

    /** Changes recorded since the last {@link #drainEvents()}; turned into events once the id is known. */
    @Transient
    private List<PendingEvent> pendingEvents = new ArrayList<>();

    private record PendingEvent(InvitationEventType type, Long actorId, InvitationStatus previousStatus,
                                String note, Instant occurredAt) {
    }

    protected Invitation() {
    }

    // ------------------------------------------------------------------ state-delegated actions

    private InvitationState state() {
        return InvitationStates.of(status);
    }

    public void accept(Long actorId, Instant now) {
        state().accept(this, actorId, now);
    }

    public void decline(Long actorId, String reason, Instant now) {
        state().decline(this, actorId, reason, now);
    }

    /** actorId == null means the system cancelled it (e.g. the slot was taken). */
    public void cancel(Long actorId, String reason, Instant now) {
        state().cancel(this, actorId, reason, now);
    }

    public void updateMeetingLink(Long actorId, String link, Instant now) {
        state().updateMeetingLink(this, actorId, link, now);
    }

    public void leaveFeedback(Long actorId, String text, Instant now) {
        leaveFeedback(actorId, text, null, now);
    }

    public void leaveFeedback(Long actorId, String text, Integer rating, Instant now) {
        state().leaveFeedback(this, actorId, text, rating, now);
    }

    /** Applies time-based transitions (PENDING -> EXPIRED, CONFIRMED -> COMPLETED). Returns true if changed. */
    public boolean advanceClock(Instant now) {
        return state().onTimePassed(this, now);
    }

    /** Entering the reminder window does not change the status or any participant actions. */
    public void remindIfDue(Instant now) {
        if (status == InvitationStatus.CONFIRMED && reminderSentAt == null
                && startTime.isAfter(now) && !startTime.isAfter(now.plus(REMINDER_LEAD_TIME))) {
            reminderSentAt = now;
            recordEvent(InvitationEventType.REMINDER, null, null, now);
        }
    }

    public Set<InvitationAction> allowedActions(Long viewerId) {
        return state().allowedActions(this, viewerId);
    }

    // ------------------------------------------------------------------ used by state objects only

    /** @param actorId who caused the change, or null for the system */
    public void transitionTo(InvitationStatus next, Long actorId, String note, Instant now) {
        InvitationStatus previous = this.status;
        this.status = next;
        this.statusNote = note;
        this.updatedAt = now;
        recordEvent(eventFor(next), actorId, previous, note, now);
    }

    /** Called by CompletedState once it has checked who may write. */
    public void addFeedbackInternal(Long authorId, String text, Integer rating, Instant now) {
        User author = isSender(authorId) ? sender : receiver;
        feedback.add(new SessionFeedback(this, author, counterpartOf(authorId), text, rating, now));
        recordEvent(InvitationEventType.FEEDBACK_LEFT, authorId, null, now);
    }

    public boolean hasFeedbackFrom(Long userId) {
        return feedbackFrom(userId).isPresent();
    }

    public Optional<SessionFeedback> feedbackFrom(Long userId) {
        return feedback.stream().filter(f -> f.getAuthor().getId().equals(userId)).findFirst();
    }

    public void setMeetingLinkInternal(String link, Long actorId, Instant now) {
        this.meetingLink = link;
        this.updatedAt = now;
        recordEvent(InvitationEventType.MEETING_LINK_CHANGED, actorId, status, null, now);
    }

    /** Records a change that does not move the status (for example written feedback). */
    public void recordEvent(InvitationEventType type, Long actorId, String note, Instant now) {
        recordEvent(type, actorId, status, note, now);
    }

    private void recordEvent(InvitationEventType type, Long actorId, InvitationStatus previous,
                             String note, Instant now) {
        pendingEvents.add(new PendingEvent(type, actorId, previous, note, now));
    }

    private static InvitationEventType eventFor(InvitationStatus status) {
        return switch (status) {
            case CONFIRMED -> InvitationEventType.ACCEPTED;
            case DECLINED -> InvitationEventType.DECLINED;
            case CANCELLED -> InvitationEventType.CANCELLED;
            case EXPIRED -> InvitationEventType.EXPIRED;
            case COMPLETED -> InvitationEventType.COMPLETED;
            case PENDING -> throw new IllegalStateException("No transition leads back to PENDING");
        };
    }

    /** Returns the events recorded since the last call and forgets them. */
    public List<InvitationEvent> drainEvents() {
        if (pendingEvents.isEmpty()) {
            return List.of();
        }
        List<InvitationEvent> events = pendingEvents.stream()
                .map(p -> new InvitationEvent(p.type(), id, sender.getId(), sender.getDisplayName(),
                        receiver.getId(), receiver.getDisplayName(), p.actorId(), p.previousStatus(), topic,
                        startTime, p.note(), p.occurredAt()))
                .toList();
        pendingEvents.clear();
        return events;
    }

    // ------------------------------------------------------------------ queries

    public boolean isSender(Long userId) {
        return userId != null && sender.getId().equals(userId);
    }

    public boolean isReceiver(Long userId) {
        return userId != null && receiver.getId().equals(userId);
    }

    public boolean isParticipant(Long userId) {
        return isSender(userId) || isReceiver(userId);
    }

    public User counterpartOf(Long userId) {
        return isSender(userId) ? receiver : sender;
    }

    public boolean overlaps(Instant start, Instant end) {
        return startTime.isBefore(end) && endTime.isAfter(start);
    }

    public Long getId() {
        return id;
    }

    public User getSender() {
        return sender;
    }

    public User getReceiver() {
        return receiver;
    }

    public Topic getTopic() {
        return topic;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public String getMessage() {
        return message;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public String getMeetingLink() {
        return meetingLink;
    }

    public String getStatusNote() {
        return statusNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    // ------------------------------------------------------------------ Builder

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private User sender;
        private User receiver;
        private Topic topic;
        private Instant startTime;
        private String message;
        private Instant createdAt;

        private Builder() {
        }

        public Builder from(User sender) {
            this.sender = sender;
            return this;
        }

        public Builder to(User receiver) {
            this.receiver = receiver;
            return this;
        }

        public Builder topic(Topic topic) {
            this.topic = topic;
            return this;
        }

        public Builder startingAt(Instant start) {
            this.startTime = start;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder createdAt(Instant now) {
            this.createdAt = now;
            return this;
        }

        /** Structural validation; business rules (availability, conflicts) are checked by the service. */
        public Invitation build() {
            Objects.requireNonNull(sender, "sender is required");
            Objects.requireNonNull(receiver, "receiver is required");
            Objects.requireNonNull(topic, "topic is required");
            Objects.requireNonNull(startTime, "start time is required");
            Objects.requireNonNull(createdAt, "creation time is required");
            if (sender.getId() != null && sender.getId().equals(receiver.getId())) {
                throw new IllegalArgumentException("You cannot invite yourself");
            }
            if (message != null && message.length() > 500) {
                throw new IllegalArgumentException("Message must be at most 500 characters");
            }
            Invitation inv = new Invitation();
            inv.sender = sender;
            inv.receiver = receiver;
            inv.topic = topic;
            inv.startTime = startTime;
            inv.endTime = startTime.plus(SESSION_LENGTH);
            inv.message = message == null || message.isBlank() ? null : message.trim();
            inv.status = InvitationStatus.PENDING;
            inv.createdAt = createdAt;
            inv.updatedAt = createdAt;
            inv.recordEvent(InvitationEventType.CREATED, sender.getId(), null, inv.message, createdAt);
            return inv;
        }
    }
}
