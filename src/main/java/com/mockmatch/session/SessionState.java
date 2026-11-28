package com.mockmatch.session;

/**
 * <b>State pattern.</b> Each lifecycle stage of an {@link InterviewSession} is a separate class
 * that knows which actions are legal in that stage and which state comes next. The session
 * simply delegates every action to its current state object, so there is no large
 * {@code switch(status)} anywhere, and an illegal action (for example completing a session that
 * was never started) is rejected by the state itself.
 */
public interface SessionState {

    SessionStatus status();

    default void confirm(InterviewSession session) {
        throw new InvalidTransitionException(status(), "confirm");
    }

    default void decline(InterviewSession session, String reason) {
        throw new InvalidTransitionException(status(), "decline");
    }

    default void start(InterviewSession session) {
        throw new InvalidTransitionException(status(), "start");
    }

    default void complete(InterviewSession session) {
        throw new InvalidTransitionException(status(), "complete");
    }

    default void cancel(InterviewSession session, String reason) {
        throw new InvalidTransitionException(status(), "cancel");
    }
}
