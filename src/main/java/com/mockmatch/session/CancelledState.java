package com.mockmatch.session;

/** Terminal state. Every action is rejected by the default methods of SessionState. */
public class CancelledState implements SessionState {

    @Override
    public SessionStatus status() {
        return SessionStatus.CANCELLED;
    }
}
