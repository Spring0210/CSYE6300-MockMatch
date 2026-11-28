package com.mockmatch.invitation.state;

import com.mockmatch.invitation.InvitationStatus;

/** Nobody responded before the start time. Terminal. All actions fall through to the rejecting defaults. */
public final class ExpiredState implements InvitationState {

    @Override
    public InvitationStatus status() {
        return InvitationStatus.EXPIRED;
    }
}
