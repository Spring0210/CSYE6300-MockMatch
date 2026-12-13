package com.mockmatch.matching;

import com.mockmatch.user.ExperienceLevel;
import com.mockmatch.user.Topic;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * One suggested partner. {@code invitedSlots} are common slots for which the requester already has
 * a pending invitation to this partner. {@code timezoneGapMinutes} is the difference between the two
 * users' UTC offsets at the earliest common slot.
 */
public record Recommendation(Long partnerId, String displayName, String timezone,
                             Set<Topic> canCoach, Set<Topic> wantsToPractice,
                             List<Instant> commonSlots, List<Instant> invitedSlots,
                             Instant earliestSlot, int commonSlotCount, String reason,
                             List<ReceivedInvitation> receivedInvitations,
                             String bio, ExperienceLevel experienceLevel, String targetRoles,
                             int timezoneGapMinutes, Double averageRating, long ratingCount) {
    public record ReceivedInvitation(Instant start, Long invitationId) {
    }
}
