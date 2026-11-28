package com.mockmatch.user;

import java.time.Instant;
import java.util.Set;

public record UserView(Long id, String email, String displayName, Role role, String timezone,
                       Set<Topic> wantsToPractice, Set<Topic> canCoach, Instant createdAt) {

    public static UserView of(User u) {
        return new UserView(u.getId(), u.getEmail(), u.getDisplayName(), u.getRole(), u.getTimezone(),
                u.getWantsToPractice(), u.getCanCoach(), u.getCreatedAt());
    }
}
