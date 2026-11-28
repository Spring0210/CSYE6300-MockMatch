package com.mockmatch.session;

/** Thrown when an action is not allowed in the session's current state. */
public class InvalidTransitionException extends IllegalStateException {
    public InvalidTransitionException(SessionStatus current, String action) {
        super("Cannot " + action + " a session that is " + current);
    }
}
