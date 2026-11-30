package com.mockmatch.matching.filter;

import com.mockmatch.matching.ScheduleSnapshot;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;

import java.time.Instant;
import java.util.List;

/** The participants, selected practice topic and schedule for a two-way practice session. */
public final class MatchContext {
    private final User requester;
    private final User candidate;
    private final Topic topic;
    private final ScheduleSnapshot schedule;
    private List<Instant> commonFreeSlots = List.of();
    private String rejection;

    public MatchContext(User requester, User candidate, Topic topic, ScheduleSnapshot schedule) {
        this.requester = requester;
        this.candidate = candidate;
        this.topic = topic;
        this.schedule = schedule;
    }

    public User requester() {
        return requester;
    }

    public User candidate() {
        return candidate;
    }

    public Topic topic() {
        return topic;
    }

    public List<Topic> topicsToCoachInReturn() {
        return candidate.getWantsToPractice().stream().filter(requester::canCoach).toList();
    }

    public ScheduleSnapshot schedule() {
        return schedule;
    }

    public List<Instant> commonFreeSlots() {
        return commonFreeSlots;
    }

    void setCommonFreeSlots(List<Instant> slots) {
        this.commonFreeSlots = List.copyOf(slots);
    }

    /** Which rule rejected the candidate, or null if every rule passed. */
    public String rejection() {
        return rejection;
    }

    void reject(String reason) {
        this.rejection = reason;
    }
}
