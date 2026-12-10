package com.mockmatch.invitation.state;

import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationAction;
import com.mockmatch.invitation.InvitationStatus;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

/** Scheduled session. Either participant may set/replace the meeting link or cancel before it starts. */
public final class ConfirmedState implements InvitationState {

    @Override
    public InvitationStatus status() {
        return InvitationStatus.CONFIRMED;
    }

    @Override
    public void updateMeetingLink(Invitation inv, Long actorId, String link, Instant now) {
        requireParticipant(inv, actorId);
        inv.setMeetingLinkInternal(link, actorId, now);
    }

    @Override
    public void cancel(Invitation inv, Long actorId, String reason, Instant now) {
        if (actorId != null) {
            requireParticipant(inv, actorId);
        }
        if (!now.isBefore(inv.getStartTime())) {
            throw ApiException.conflict("The session has already started and can no longer be cancelled");
        }
        String who = actorId == null ? "system" : inv.isSender(actorId)
                ? inv.getSender().getDisplayName() : inv.getReceiver().getDisplayName();
        inv.transitionTo(InvitationStatus.CANCELLED, actorId, "Cancelled by " + who + PendingState.suffix(reason), now);
    }

    @Override
    public boolean onTimePassed(Invitation inv, Instant now) {
        if (!now.isBefore(inv.getEndTime())) {
            inv.transitionTo(InvitationStatus.COMPLETED, null, null, now);
            return true;
        }
        return false;
    }

    @Override
    public Set<InvitationAction> allowedActions(Invitation inv, Long viewerId) {
        return inv.isParticipant(viewerId)
                ? EnumSet.of(InvitationAction.UPDATE_LINK, InvitationAction.CANCEL)
                : EnumSet.noneOf(InvitationAction.class);
    }

    private static void requireParticipant(Invitation inv, Long actorId) {
        if (!inv.isParticipant(actorId)) {
            throw ApiException.forbidden("Only the two participants can change this session");
        }
    }
}
