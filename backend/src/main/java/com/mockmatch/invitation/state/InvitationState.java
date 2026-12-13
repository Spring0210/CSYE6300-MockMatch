package com.mockmatch.invitation.state;

import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationAction;
import com.mockmatch.invitation.InvitationStatus;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

/**
 * <b>State pattern.</b> One implementation per {@link InvitationStatus}. Every action is illegal
 * by default; each concrete state overrides only the transitions it allows, and also decides
 * which actions a viewer may see (so the UI never shows a button the server would reject).
 */
public interface InvitationState {

    InvitationStatus status();

    default void accept(Invitation inv, Long actorId, Instant now) {
        throw new IllegalTransitionException(status(), "accept");
    }

    default void decline(Invitation inv, Long actorId, String reason, Instant now) {
        throw new IllegalTransitionException(status(), "decline");
    }

    default void cancel(Invitation inv, Long actorId, String reason, Instant now) {
        throw new IllegalTransitionException(status(), "cancel");
    }

    default void updateMeetingLink(Invitation inv, Long actorId, String link, Instant now) {
        throw new IllegalTransitionException(status(), "update the meeting link of");
    }

    default void leaveFeedback(Invitation inv, Long actorId, String text, Integer rating, Instant now) {
        throw new IllegalTransitionException(status(), "leave feedback on");
    }

    /** Time-driven transition; returns true when the state changed. */
    default boolean onTimePassed(Invitation inv, Instant now) {
        return false;
    }

    default Set<InvitationAction> allowedActions(Invitation inv, Long viewerId) {
        return EnumSet.noneOf(InvitationAction.class);
    }
}
