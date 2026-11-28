package com.mockmatch.session;

/** The system proposed a match; the interviewer still has to accept or decline it. */
public class PendingConfirmationState implements SessionState {

    @Override
    public SessionStatus status() {
        return SessionStatus.PENDING_CONFIRMATION;
    }

    @Override
    public void confirm(InterviewSession s) {
        s.transitionTo(new ScheduledState(), "Interviewer confirmed");
    }

    @Override
    public void decline(InterviewSession s, String reason) {
        s.transitionTo(new CancelledState(), "Declined by interviewer: " + reason);
    }

    @Override
    public void cancel(InterviewSession s, String reason) {
        s.transitionTo(new CancelledState(), "Cancelled before confirmation: " + reason);
    }
}
