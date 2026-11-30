package com.mockmatch.matching;

import com.mockmatch.invitation.Invitation;
import com.mockmatch.profile.AvailabilitySlot;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.TreeSet;

/**
 * Read-only picture of everyone's future availability and confirmed sessions, loaded once per
 * request so eligibility can be evaluated without a query for every candidate.
 */
public final class ScheduleSnapshot {
    private final Map<Long, NavigableSet<Instant>> freeSlots = new HashMap<>();
    private final Map<Long, List<Invitation>> confirmed = new HashMap<>();

    public ScheduleSnapshot(Collection<AvailabilitySlot> slots, Collection<Invitation> confirmedSessions) {
        for (AvailabilitySlot s : slots) {
            freeSlots.computeIfAbsent(s.getUser().getId(), k -> new TreeSet<>()).add(s.getStartTime());
        }
        for (Invitation i : confirmedSessions) {
            confirmed.computeIfAbsent(i.getSender().getId(), k -> new ArrayList<>()).add(i);
            confirmed.computeIfAbsent(i.getReceiver().getId(), k -> new ArrayList<>()).add(i);
        }
    }

    public NavigableSet<Instant> slotsOf(Long userId) {
        return freeSlots.getOrDefault(userId, new TreeSet<>());
    }

    /** True when the user already has a confirmed session overlapping a session starting at {@code start}. */
    public boolean isBusy(Long userId, Instant start) {
        Instant end = start.plus(Invitation.SESSION_LENGTH);
        return confirmed.getOrDefault(userId, List.of()).stream().anyMatch(i -> i.overlaps(start, end));
    }

    /** Slots both users listed, where neither is already booked. Sorted ascending. */
    public List<Instant> commonFreeSlots(Long a, Long b) {
        NavigableSet<Instant> common = new TreeSet<>(slotsOf(a));
        common.retainAll(slotsOf(b));
        return common.stream().filter(t -> !isBusy(a, t) && !isBusy(b, t)).toList();
    }
}
