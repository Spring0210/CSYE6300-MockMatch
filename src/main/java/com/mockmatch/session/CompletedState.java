package com.mockmatch.session;

/** Terminal state. In Milestone 2 this is where feedback and ratings are collected. */
public class CompletedState implements SessionState {

    @Override
    public SessionStatus status() {
        return SessionStatus.COMPLETED;
    }
}
