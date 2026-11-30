package com.mockmatch.invitation;

import com.mockmatch.invitation.state.InvitationState;
import com.mockmatch.invitation.state.InvitationStates;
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
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;

/**
 * A practice-session invitation. The sender practises {@link #topic}; the receiver acts as the
 * interviewer. Once confirmed the same record represents the scheduled session.
 *
 * <p><b>State pattern (context).</b> Every lifecycle action is delegated to the state object that
 * matches the current {@link InvitationStatus}; the states decide what is legal and what comes next.</p>
 *
 * <p><b>Builder pattern.</b> New invitations can only be created through {@link #builder()}.</p>
 */
@Entity
@Table(name = "invitations", indexes = {
        @Index(name = "idx_inv_sender", columnList = "sender_id"),
        @Index(name = "idx_inv_receiver", columnList = "receiver_id"),
        @Index(name = "idx_inv_status_start", columnList = "status,startTime")})
public class Invitation {
    public static final Duration SESSION_LENGTH = Duration.ofMinutes(60);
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

    /** Optimistic locking: two people acting on the same invitation at once cannot both win. */
    @Version
    private Long version;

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

    /** Applies time-based transitions (PENDING -> EXPIRED, CONFIRMED -> COMPLETED). Returns true if changed. */
    public boolean advanceClock(Instant now) {
        return state().onTimePassed(this, now);
    }

    public Set<InvitationAction> allowedActions(Long viewerId) {
        return state().allowedActions(this, viewerId);
    }

    // ------------------------------------------------------------------ used by state objects only

    public void transitionTo(InvitationStatus next, String note, Instant now) {
        this.status = next;
        this.statusNote = note;
        this.updatedAt = now;
    }

    public void setMeetingLinkInternal(String link, Instant now) {
        this.meetingLink = link;
        this.updatedAt = now;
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
            return inv;
        }
    }
}
