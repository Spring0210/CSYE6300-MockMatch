package com.mockmatch.session;

public enum SessionStatus {
    PENDING_CONFIRMATION, SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED;

    public boolean isActive() {
        return this == PENDING_CONFIRMATION || this == SCHEDULED || this == IN_PROGRESS;
    }
}
