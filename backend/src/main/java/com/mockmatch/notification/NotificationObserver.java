package com.mockmatch.notification;

import com.mockmatch.invitation.InvitationStatus;
import com.mockmatch.user.UserRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * <b>Concrete observer.</b> Turns invitation events into in-app notifications. People are not told
 * about their own actions; system events (expiry, completion, automatic cancellation) go to both.
 */
@Component
@Order(1)
public class NotificationObserver implements InvitationObserver {
    private final NotificationRepository notifications;
    private final UserRepository users;

    public NotificationObserver(NotificationRepository notifications, UserRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    @Override
    public void onInvitationEvent(InvitationEvent e) {
        for (Long recipient : recipients(e)) {
            notifications.save(new Notification(users.getReferenceById(recipient), e, text(e, recipient)));
        }
    }

    private static List<Long> recipients(InvitationEvent e) {
        return switch (e.type()) {
            case CREATED -> List.of(e.receiverId());
            case ACCEPTED, DECLINED -> List.of(e.senderId());
            case EXPIRED, COMPLETED, REMINDER -> List.of(e.senderId(), e.receiverId());
            case CANCELLED -> e.bySystem() ? List.of(e.senderId(), e.receiverId())
                    : List.of(e.otherParticipant(e.actorId()));
            case MEETING_LINK_CHANGED, FEEDBACK_LEFT -> List.of(e.otherParticipant(e.actorId()));
        };
    }

    static String text(InvitationEvent e, Long recipient) {
        String actor = e.actorName();
        String other = e.nameOf(e.otherParticipant(recipient));
        return switch (e.type()) {
            case CREATED -> actor + " invited you to practise " + e.topic().label();
            case ACCEPTED -> actor + " accepted your invitation";
            case DECLINED -> actor + " declined your invitation" + (e.note() == null ? "" : ": " + e.note());
            case CANCELLED -> e.bySystem()
                    ? "Your " + e.topic().label() + " invitation with " + other + " was cancelled: " + e.note()
                    : e.previousStatus() == InvitationStatus.PENDING
                        ? actor + " withdrew their invitation"
                        : actor + " cancelled your session";
            case EXPIRED -> "Your invitation with " + other + " expired without a response";
            case COMPLETED -> "Your session with " + other + " is complete. Leave feedback";
            case REMINDER -> "Your " + e.topic().label() + " session with " + other + " starts within the hour";
            case MEETING_LINK_CHANGED -> actor + " updated the meeting link";
            case FEEDBACK_LEFT -> actor + " left feedback on your session";
        };
    }
}
