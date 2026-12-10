package com.mockmatch.invitation.state;

import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationAction;
import com.mockmatch.invitation.InvitationStatus;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

/**
 * The session time has passed. Terminal for the lifecycle, but each participant may now leave one
 * piece of written feedback for the other: the only action this state allows.
 */
public final class CompletedState implements InvitationState {

    @Override
    public InvitationStatus status() {
        return InvitationStatus.COMPLETED;
    }

    @Override
    public void leaveFeedback(Invitation inv, Long actorId, String text, Instant now) {
        if (!inv.isParticipant(actorId)) {
            throw ApiException.forbidden("Only the two participants can leave feedback");
        }
        if (inv.hasFeedbackFrom(actorId)) {
            throw ApiException.conflict("You already left feedback for this session");
        }
        inv.addFeedbackInternal(actorId, text, now);
    }

    @Override
    public Set<InvitationAction> allowedActions(Invitation inv, Long viewerId) {
        return inv.isParticipant(viewerId) && !inv.hasFeedbackFrom(viewerId)
                ? EnumSet.of(InvitationAction.LEAVE_FEEDBACK)
                : EnumSet.noneOf(InvitationAction.class);
    }
}
