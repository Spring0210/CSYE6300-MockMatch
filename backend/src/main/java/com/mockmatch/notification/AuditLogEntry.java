package com.mockmatch.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Append-only record of one invitation event, for administrators. */
@Entity
@Table(name = "audit_log")
public class AuditLogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private InvitationEventType type;

    private Long invitationId;

    /** Null when the system caused the event. */
    private Long actorId;

    @Column(nullable = false, length = 300)
    private String summary;

    @Column(nullable = false)
    private Instant occurredAt;

    protected AuditLogEntry() {
    }

    public AuditLogEntry(InvitationEvent event, String summary) {
        this.type = event.type();
        this.invitationId = event.invitationId();
        this.actorId = event.actorId();
        this.summary = summary.length() > 300 ? summary.substring(0, 297) + "..." : summary;
        this.occurredAt = event.occurredAt();
    }

    public Long getId() {
        return id;
    }

    public InvitationEventType getType() {
        return type;
    }

    public Long getInvitationId() {
        return invitationId;
    }

    public Long getActorId() {
        return actorId;
    }

    public String getSummary() {
        return summary;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
