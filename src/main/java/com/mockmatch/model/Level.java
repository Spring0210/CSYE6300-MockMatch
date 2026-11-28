package com.mockmatch.model;

/** Seniority level shared by candidates (target level) and interviewers (own level). */
public enum Level {
    JUNIOR(1), MID(2), SENIOR(3), STAFF(4);

    private final int rank;

    Level(int rank) {
        this.rank = rank;
    }

    public int rank() {
        return rank;
    }

    /** An interviewer may only interview candidates at or below their own level. */
    public boolean canInterview(Level target) {
        return this.rank >= target.rank;
    }
}
