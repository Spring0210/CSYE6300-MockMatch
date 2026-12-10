package com.mockmatch.matching.eligibility;

import com.mockmatch.matching.ScheduleSnapshot;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/** The participants, selected practice topic and schedule for a two-way practice session. */
public final class MatchContext {
    private final User requester;
    private final User candidate;
    private final Topic topic;
    private final ScheduleSnapshot schedule;
    private final Set<Long> blockedPartnerIds;
    private String topicMatchReason;
    private List<Instant> commonFreeSlots = List.of();
    private String rejection;

    public MatchContext(User requester, User candidate, Topic topic, ScheduleSnapshot schedule) {
        this(requester, candidate, topic, schedule, Set.of());
    }

    /** @param blockedPartnerIds students the requester may not be matched with, in either direction */
    public MatchContext(User requester, User candidate, Topic topic, ScheduleSnapshot schedule,
                        Set<Long> blockedPartnerIds) {
        this.requester = requester;
        this.candidate = candidate;
        this.topic = topic;
        this.schedule = schedule;
        this.blockedPartnerIds = Set.copyOf(blockedPartnerIds);
    }

    public Set<Long> blockedPartnerIds() {
        return blockedPartnerIds;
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

    public String topicMatchReason() {
        return topicMatchReason;
    }

    void setTopicMatchReason(String reason) {
        this.topicMatchReason = reason;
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
