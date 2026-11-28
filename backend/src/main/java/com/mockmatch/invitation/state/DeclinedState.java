package com.mockmatch.invitation.state;

import com.mockmatch.invitation.InvitationStatus;

/** The receiver said no. Terminal: nothing else can happen. All actions fall through to the rejecting defaults. */
public final class DeclinedState implements InvitationState {

    @Override
    public InvitationStatus status() {
        return InvitationStatus.DECLINED;
    }
}
