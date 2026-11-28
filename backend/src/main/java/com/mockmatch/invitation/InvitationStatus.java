package com.mockmatch.invitation;

public enum InvitationStatus {
    PENDING, CONFIRMED, DECLINED, CANCELLED, EXPIRED, COMPLETED;

    public boolean isTerminal() {
        return this != PENDING && this != CONFIRMED;
    }
}
