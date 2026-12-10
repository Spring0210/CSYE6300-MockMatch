package com.mockmatch.profile;

import com.mockmatch.user.ExperienceLevel;
import com.mockmatch.user.Topic;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.Set;

public final class ProfileDtos {
    private ProfileDtos() {
    }

    /** Any field left null leaves the existing value unchanged. */
    public record UpdateProfileRequest(String displayName, String timezone,
                                       Set<Topic> wantsToPractice, Set<Topic> canCoach,
                                       String bio, ExperienceLevel experienceLevel, String targetRoles) {
    }

    /** start is the slot's beginning instant; the session length is fixed elsewhere. */
    public record AddSlotRequest(@NotNull Instant start) {
    }

    /** booked = a confirmed session already occupies this slot. */
    public record SlotView(Long id, Instant start, Instant end, boolean booked) {
    }
}
