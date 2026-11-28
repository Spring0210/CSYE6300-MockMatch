package com.mockmatch.invitation.state;

import com.mockmatch.invitation.InvitationStatus;

import java.util.EnumMap;
import java.util.Map;

/** Maps the persisted status column to its (stateless, shared) state object. */
public final class InvitationStates {
    private static final Map<InvitationStatus, InvitationState> STATES = new EnumMap<>(InvitationStatus.class);

    static {
        register(new PendingState());
        register(new ConfirmedState());
        register(new DeclinedState());
        register(new CancelledState());
        register(new ExpiredState());
        register(new CompletedState());
    }

    private InvitationStates() {
    }

    private static void register(InvitationState s) {
        STATES.put(s.status(), s);
    }

    public static InvitationState of(InvitationStatus status) {
        return STATES.get(status);
    }
}
