package com.mockmatch.notification;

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

import java.time.Instant;

/** One in-app message for one user. The text never contains a formatted time; see {@link #sessionStart}. */
@Entity
@Table(name = "notifications", indexes = @Index(name = "idx_notif_recipient", columnList = "recipient_id,createdAt"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id")
    private User recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private InvitationEventType type;

    private Long invitationId;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Topic topic;

    /** Start of the session the notification is about; the browser formats it in the user's zone. */
    private Instant sessionStart;

    @Column(nullable = false, length = 300)
    private String text;

    /** Null while unread. ("read" itself is a reserved word in MySQL.) */
    private Instant readAt;

    @Column(nullable = false)
    private Instant createdAt;

    protected Notification() {
    }

    public Notification(User recipient, InvitationEvent event, String text) {
        this.recipient = recipient;
        this.type = event.type();
        this.invitationId = event.invitationId();
        this.topic = event.topic();
        this.sessionStart = event.startTime();
        this.text = text.length() > 300 ? text.substring(0, 297) + "..." : text;
        this.createdAt = event.occurredAt();
    }

    public void markRead(Instant now) {
        if (readAt == null) {
            readAt = now;
        }
    }

    public Long getId() {
        return id;
    }

    public User getRecipient() {
        return recipient;
    }

    public InvitationEventType getType() {
        return type;
    }

    public Long getInvitationId() {
        return invitationId;
    }

    public Topic getTopic() {
        return topic;
    }

    public Instant getSessionStart() {
        return sessionStart;
    }

    public String getText() {
        return text;
    }

    public boolean isRead() {
        return readAt != null;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
