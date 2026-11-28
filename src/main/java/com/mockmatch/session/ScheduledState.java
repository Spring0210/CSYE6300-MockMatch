package com.mockmatch.session;

/** Both sides agreed on the slot; the interview can start or be cancelled. */
public class ScheduledState implements SessionState {

    @Override
    public SessionStatus status() {
        return SessionStatus.SCHEDULED;
    }

    @Override
    public void start(InterviewSession s) {
        s.transitionTo(new InProgressState(), "Interview started");
    }

    @Override
    public void cancel(InterviewSession s, String reason) {
        s.transitionTo(new CancelledState(), "Cancelled: " + reason);
    }
}
