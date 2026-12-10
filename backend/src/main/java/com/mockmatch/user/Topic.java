package com.mockmatch.user;

/** Question types supported in version 1. */
public enum Topic {
    ALGORITHM("Algorithm"), OOD("OOD"), BQ("BQ");

    private final String label;

    Topic(String label) {
        this.label = label;
    }

    /** Short name for sentences shown to people, e.g. "practise Algorithm". */
    public String label() {
        return label;
    }
}
