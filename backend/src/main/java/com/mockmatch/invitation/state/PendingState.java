package com.mockmatch.invitation.state;

import com.mockmatch.common.ApiException;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.invitation.InvitationAction;
import com.mockmatch.invitation.InvitationStatus;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

/** Waiting for the receiver. Receiver: accept / decline. Sender: withdraw (cancel). */
public final class PendingState implements InvitationState {

    @Override
    public InvitationStatus status() {
        return InvitationStatus.PENDING;
    }

    @Override
    public void accept(Invitation inv, Long actorId, Instant now) {
        requireReceiver(inv, actorId);
        if (!now.isBefore(inv.getStartTime())) {
            throw ApiException.conflict("This invitation has expired");
        }
        inv.transitionTo(InvitationStatus.CONFIRMED, actorId, null, now);
    }

    @Override
    public void decline(Invitation inv, Long actorId, String reason, Instant now) {
        requireReceiver(inv, actorId);
        inv.transitionTo(InvitationStatus.DECLINED, actorId, blankToNull(reason), now);
    }

    @Override
    public void cancel(Invitation inv, Long actorId, String reason, Instant now) {
        if (actorId != null && !inv.isSender(actorId)) {
            throw ApiException.forbidden("Only the sender can withdraw a pending invitation");
        }
        String note = actorId == null ? reason : "Withdrawn by sender" + suffix(reason);
        inv.transitionTo(InvitationStatus.CANCELLED, actorId, note, now);
    }

    @Override
    public boolean onTimePassed(Invitation inv, Instant now) {
        if (!now.isBefore(inv.getStartTime())) {
            inv.transitionTo(InvitationStatus.EXPIRED, null, "No response before the start time", now);
            return true;
        }
        return false;
    }

    @Override
    public Set<InvitationAction> allowedActions(Invitation inv, Long viewerId) {
        if (inv.isReceiver(viewerId)) {
            return EnumSet.of(InvitationAction.ACCEPT, InvitationAction.DECLINE);
        }
        if (inv.isSender(viewerId)) {
            return EnumSet.of(InvitationAction.CANCEL);
        }
        return EnumSet.noneOf(InvitationAction.class);
    }

    private static void requireReceiver(Invitation inv, Long actorId) {
        if (!inv.isReceiver(actorId)) {
            throw ApiException.forbidden("Only " + inv.getReceiver().getDisplayName() + " can respond to this invitation");
        }
    }

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    static String suffix(String reason) {
        String r = blankToNull(reason);
        return r == null ? "" : ": " + r;
    }
}
