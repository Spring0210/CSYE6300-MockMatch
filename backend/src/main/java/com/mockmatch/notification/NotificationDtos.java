package com.mockmatch.notification;

import com.mockmatch.user.Topic;

import java.time.Instant;

public final class NotificationDtos {
    private NotificationDtos() {
    }

    public record NotificationView(Long id, InvitationEventType type, Long invitationId, Topic topic,
                                   Instant sessionStart, String text, boolean read, Instant createdAt) {
        static NotificationView of(Notification n) {
            return new NotificationView(n.getId(), n.getType(), n.getInvitationId(), n.getTopic(),
                    n.getSessionStart(), n.getText(), n.isRead(), n.getCreatedAt());
        }
    }

    public record UnreadCount(long count) {
    }

    public record AuditLogView(Long id, InvitationEventType type, Long invitationId, Long actorId,
                               String summary, Instant occurredAt) {
        static AuditLogView of(AuditLogEntry a) {
            return new AuditLogView(a.getId(), a.getType(), a.getInvitationId(), a.getActorId(),
                    a.getSummary(), a.getOccurredAt());
        }
    }
}
