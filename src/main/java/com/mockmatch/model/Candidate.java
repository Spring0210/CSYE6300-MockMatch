package com.mockmatch.model;

import java.util.Set;

/** A user who wants to practise interviews. */
public class Candidate extends User {
    private final String targetRole;

    public Candidate(String id, String name, String email, Level level, Set<String> skills, String targetRole) {
        super(id, name, email, level, skills);
        this.targetRole = targetRole;
    }

    public String getTargetRole() {
        return targetRole;
    }

    @Override
    public UserType getType() {
        return UserType.CANDIDATE;
    }

    @Override
    public String toString() {
        return super.toString() + " targetRole=" + targetRole;
    }
}
