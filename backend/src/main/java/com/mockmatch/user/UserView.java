package com.mockmatch.user;

import java.time.Instant;
import java.util.Set;

/** Public-facing projection of a User; omits the password hash and other internal fields. */
public record UserView(Long id, String email, String displayName, Role role, String timezone,
                       Set<Topic> wantsToPractice, Set<Topic> canCoach, Instant createdAt,
                       String bio, ExperienceLevel experienceLevel, String targetRoles) {

    public static UserView of(User u) {
        return new UserView(u.getId(), u.getEmail(), u.getDisplayName(), u.getRole(), u.getTimezone(),
                u.getWantsToPractice(), u.getCanCoach(), u.getCreatedAt(),
                u.getBio(), u.getExperienceLevel(), u.getTargetRoles());
    }
}
