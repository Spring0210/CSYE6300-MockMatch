package com.mockmatch.session;

/** The interview is happening. It can only be completed; it can no longer be cancelled. */
public class InProgressState implements SessionState {

    @Override
    public SessionStatus status() {
        return SessionStatus.IN_PROGRESS;
    }

    @Override
    public void complete(InterviewSession s) {
        s.transitionTo(new CompletedState(), "Interview completed");
    }
}
