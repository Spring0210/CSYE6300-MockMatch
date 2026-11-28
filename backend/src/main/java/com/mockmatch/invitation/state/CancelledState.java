package com.mockmatch.invitation.state;

import com.mockmatch.invitation.InvitationStatus;

/** Withdrawn, cancelled by a participant, or superseded by another confirmed session. Terminal. All actions fall through to the rejecting defaults. */
public final class CancelledState implements InvitationState {

    @Override
    public InvitationStatus status() {
        return InvitationStatus.CANCELLED;
    }
}
