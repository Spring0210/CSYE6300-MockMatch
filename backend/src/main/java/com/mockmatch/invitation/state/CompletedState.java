package com.mockmatch.invitation.state;

import com.mockmatch.invitation.InvitationStatus;

/** The session time has passed. Terminal (written feedback is planned for P1). All actions fall through to the rejecting defaults. */
public final class CompletedState implements InvitationState {

    @Override
    public InvitationStatus status() {
        return InvitationStatus.COMPLETED;
    }
}
