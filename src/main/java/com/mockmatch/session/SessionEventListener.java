package com.mockmatch.session;

/**
 * Callback a session uses to tell its mediator that it changed state. The session does not know
 * about interviewers' calendars or request bookkeeping; the mediator reacts to the change.
 */
public interface SessionEventListener {
    void onSessionStateChanged(InterviewSession session, SessionStatus from, SessionStatus to);
}
