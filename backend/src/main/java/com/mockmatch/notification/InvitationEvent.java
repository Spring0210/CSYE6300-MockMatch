package com.mockmatch.notification;

import com.mockmatch.invitation.InvitationStatus;
import com.mockmatch.user.Topic;

import java.time.Instant;

/**
 * Immutable description of one change to an invitation, passed to every {@link InvitationObserver}.
 *
 * @param actorId        who caused the change, or null when the system did (scheduler, auto-cancel)
 * @param previousStatus the status before the change; null for {@link InvitationEventType#CREATED}
 */
public record InvitationEvent(InvitationEventType type, Long invitationId,
                              Long senderId, String senderName, Long receiverId, String receiverName,
                              Long actorId, InvitationStatus previousStatus, Topic topic, Instant startTime,
                              String note, Instant occurredAt) {

    public boolean bySystem() {
        return actorId == null;
    }

    /** Display name of the actor, or null for system events. */
    public String actorName() {
        return actorId == null ? null : nameOf(actorId);
    }

    /** The participant who is not {@code userId}. */
    public Long otherParticipant(Long userId) {
        return senderId.equals(userId) ? receiverId : senderId;
    }

    public String nameOf(Long userId) {
        if (senderId.equals(userId)) {
            return senderName;
        }
        return receiverId.equals(userId) ? receiverName : null;
    }
}
