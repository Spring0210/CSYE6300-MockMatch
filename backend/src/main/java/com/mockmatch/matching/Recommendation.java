package com.mockmatch.matching;

import com.mockmatch.user.Topic;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * One suggested partner. {@code invitedSlots} are common slots for which the requester already has
 * a pending invitation to this partner.
 */
public record Recommendation(Long partnerId, String displayName, String timezone,
                             Set<Topic> canCoach, Set<Topic> wantsToPractice,
                             List<Instant> commonSlots, List<Instant> invitedSlots,
                             Instant earliestSlot, int commonSlotCount, String reason,
                             List<ReceivedInvitation> receivedInvitations) {
    public record ReceivedInvitation(Instant start, Long invitationId) {
    }
}
