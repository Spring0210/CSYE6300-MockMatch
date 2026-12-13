package com.mockmatch;

import com.mockmatch.config.AppConfig;
import com.mockmatch.invitation.Invitation;
import com.mockmatch.matching.Recommendation;
import com.mockmatch.matching.ScheduleSnapshot;
import com.mockmatch.matching.eligibility.MatchContext;
import com.mockmatch.matching.eligibility.PartnerEligibility;
import com.mockmatch.matching.eligibility.StudentEligibility;
import com.mockmatch.matching.eligibility.TopicEligibilityDecorator;
import com.mockmatch.matching.strategy.BestRatedStrategy;
import com.mockmatch.matching.strategy.EarliestAvailableStrategy;
import com.mockmatch.matching.strategy.MostCommonSlotsStrategy;
import com.mockmatch.matching.strategy.SimilarTimezoneStrategy;
import com.mockmatch.profile.AvailabilitySlot;
import com.mockmatch.user.Topic;
import com.mockmatch.user.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MatchingRulesTest {
    private final Instant tonight = Instant.parse("2026-12-01T01:00:00Z");
    private final Instant t19 = Instant.parse("2026-12-02T00:00:00Z");
    private final Instant t20 = t19.plusSeconds(3600);
    private final Instant t21 = t19.plusSeconds(7200);

    private final User murphy = TestUsers.student(1, "Murphy", Set.of(Topic.OOD), Set.of(Topic.ALGORITHM));
    private final User ben = TestUsers.student(2, "Ben", Set.of(Topic.ALGORITHM), Set.of(Topic.OOD));
    private final User kevin = TestUsers.student(3, "Kevin", Set.of(Topic.ALGORITHM), Set.of(Topic.OOD));
    private final User algoOnly = TestUsers.student(4, "Ada", Set.of(Topic.ALGORITHM), Set.of(Topic.ALGORITHM));
    private final PartnerEligibility eligibility = new AppConfig().partnerEligibility();

    private List<AvailabilitySlot> slots() {
        List<AvailabilitySlot> s = new ArrayList<>();
        for (Instant t : List.of(tonight, t19, t20, t21)) s.add(new AvailabilitySlot(murphy, t));
        s.add(new AvailabilitySlot(ben, tonight));
        for (Instant t : List.of(t19, t20, t21)) s.add(new AvailabilitySlot(kevin, t));
        for (Instant t : List.of(tonight, t19)) s.add(new AvailabilitySlot(algoOnly, t));
        return s;
    }

    /** A recommendation with only the fields the ranking strategies read. */
    static Recommendation rec(long id, String name, List<Instant> slots) {
        return rec(id, name, slots, 0);
    }

    static Recommendation rec(long id, String name, List<Instant> slots, int timezoneGapMinutes) {
        return new Recommendation(id, name, "UTC", Set.of(), Set.of(), slots, List.of(), slots.get(0), slots.size(),
                "", List.of(), null, null, null, timezoneGapMinutes, null, 0);
    }

    private MatchContext run(User candidate, ScheduleSnapshot snapshot) {
        MatchContext ctx = new MatchContext(murphy, candidate, Topic.OOD, snapshot);
        eligibility.evaluate(ctx);
        return ctx;
    }

    @Test
    void decoratedEligibilityComputesCommonSlotsAndExplainsRejections() {
        ScheduleSnapshot snap = new ScheduleSnapshot(slots(), List.of());
        assertNull(run(ben, snap).rejection());
        assertEquals(List.of(tonight), run(ben, snap).commonFreeSlots());
        assertEquals(List.of(t19, t20, t21), run(kevin, snap).commonFreeSlots());
        assertEquals("No shared practice topic or two-way coaching match with Ada", run(algoOnly, snap).rejection());
        assertEquals("You cannot practise with yourself", run(murphy, snap).rejection());
        assertEquals("Administrator accounts cannot take part in practice sessions",
                run(TestUsers.admin(9), snap).rejection());
    }

    @Test
    void differentPracticeTopicsRequireCoachingInBothDirections() {
        ScheduleSnapshot snap = new ScheduleSnapshot(slots(), List.of());
        MatchContext eligible = run(ben, snap);
        assertNull(eligible.rejection());
        assertEquals("Can coach you on OOD · You can coach them on Algorithm", eligible.topicMatchReason());

        murphy.updateProfile(null, null, null, Set.of());
        assertNotNull(run(ben, snap).rejection());
    }

    @Test
    void sameTopicPeersWithoutCoachingSkillsStillNeedACommonFreeHour() {
        murphy.updateProfile(null, null, null, Set.of());
        ben.updateProfile(null, null, Set.of(Topic.OOD), Set.of());
        MatchContext eligible = run(ben, new ScheduleSnapshot(slots(), List.of()));
        assertNull(eligible.rejection());
        assertEquals("Both want to practise OOD", eligible.topicMatchReason());
        assertEquals(List.of(tonight), eligible.commonFreeSlots());

        Invitation busy = Invitation.builder().from(kevin).to(ben).topic(Topic.ALGORITHM)
                .startingAt(tonight).createdAt(tonight.minusSeconds(3600)).build();
        busy.accept(ben.getId(), tonight.minusSeconds(1800));
        assertEquals("No common free time slot with Ben", run(ben, new ScheduleSnapshot(slots(), List.of(busy))).rejection());
    }

    @Test
    void sharedTopicReasonTakesPrecedenceWhenBothPathsApply() {
        ben.updateProfile(null, null, Set.of(Topic.OOD, Topic.ALGORITHM), null);
        MatchContext eligible = run(ben, new ScheduleSnapshot(slots(), List.of()));
        assertNull(eligible.rejection());
        assertEquals("Both want to practise OOD", eligible.topicMatchReason());
    }

    @Test
    void confirmedSessionsRemoveBusySlots() {
        Invitation kevinBusy = Invitation.builder().from(algoOnly).to(kevin).topic(Topic.OOD).startingAt(t19)
                .createdAt(tonight.minusSeconds(86400)).build();
        kevinBusy.accept(3L, tonight.minusSeconds(3600));
        ScheduleSnapshot snap = new ScheduleSnapshot(slots(), List.of(kevinBusy));
        assertEquals(List.of(t20, t21), run(kevin, snap).commonFreeSlots());
    }

    @Test
    void partialOverlapOnEitherSideBlocksAnHourButAdjacentBookingsDoNot() {
        Invitation murphyBusy = Invitation.builder().from(murphy).to(ben).topic(Topic.OOD)
                .startingAt(t19.minusSeconds(1800)).createdAt(tonight).build();
        murphyBusy.accept(ben.getId(), tonight);
        Invitation kevinBusy = Invitation.builder().from(algoOnly).to(kevin).topic(Topic.OOD)
                .startingAt(t21).createdAt(tonight).build();
        kevinBusy.accept(kevin.getId(), tonight);

        ScheduleSnapshot snap = new ScheduleSnapshot(slots(), List.of(murphyBusy, kevinBusy));
        assertEquals(List.of(t20), run(kevin, snap).commonFreeSlots());
    }

    @Test
    void availabilityDecoratorAddsASharedHourRequirementToATopicMatch() {
        ScheduleSnapshot snap = new ScheduleSnapshot(List.of(new AvailabilitySlot(murphy, tonight),
                new AvailabilitySlot(kevin, t19)), List.of());
        PartnerEligibility topicEligibility = new TopicEligibilityDecorator(new StudentEligibility());
        MatchContext topicMatch = new MatchContext(murphy, kevin, Topic.OOD, snap);
        assertTrue(topicEligibility.evaluate(topicMatch));
        assertNotNull(topicMatch.topicMatchReason());
        assertEquals("No common free time slot with Kevin", run(kevin, snap).rejection());
    }

    @Test
    void switchingStrategyChangesTheTopRecommendation() {
        Recommendation benRec = rec(2L, "Ben", List.of(tonight));
        Recommendation kevinRec = rec(3L, "Kevin", List.of(t19, t20, t21));
        List<Recommendation> list = new ArrayList<>(List.of(kevinRec, benRec));

        list.sort(new EarliestAvailableStrategy().comparator());
        assertEquals("Ben", list.get(0).displayName());
        list.sort(new MostCommonSlotsStrategy().comparator());
        assertEquals("Kevin", list.get(0).displayName());
    }

    @Test
    void rankingTiesBetweenStudentsWithTheSameNameUseTheirIds() {
        Recommendation lowerId = rec(2L, "Alex", List.of(tonight));
        Recommendation higherId = rec(3L, "alex", List.of(tonight));
        for (var strategy : List.of(new EarliestAvailableStrategy(), new MostCommonSlotsStrategy(), new BestRatedStrategy())) {
            assertEquals(List.of(lowerId, higherId),
                    List.of(higherId, lowerId).stream().sorted(strategy.comparator()).toList());
        }
    }

    @Test
    void blockedCandidateIsRejectedWithNeutralReason() {
        ScheduleSnapshot snap = new ScheduleSnapshot(slots(), List.of());
        MatchContext blocked = new MatchContext(murphy, ben, Topic.OOD, snap, Set.of(ben.getId()));
        assertFalse(eligibility.evaluate(blocked));
        assertEquals("You can't practise with Ben right now", blocked.rejection());

        MatchContext other = new MatchContext(murphy, kevin, Topic.OOD, snap, Set.of(ben.getId()));
        assertTrue(eligibility.evaluate(other));
    }

    @Test
    void similarTimezoneRanksTheSmallestOffsetGapFirstThenTheEarliestSlot() {
        Recommendation far = rec(2L, "Far", List.of(tonight), 180);
        Recommendation sameLater = rec(3L, "SameLater", List.of(t19), 0);
        Recommendation sameEarlier = rec(4L, "SameEarlier", List.of(tonight), 0);
        Recommendation near = rec(5L, "Near", List.of(tonight), 60);
        List<String> order = List.of(far, sameLater, near, sameEarlier).stream()
                .sorted(new SimilarTimezoneStrategy().comparator()).map(Recommendation::displayName).toList();
        assertEquals(List.of("SameEarlier", "SameLater", "Near", "Far"), order);
        assertEquals("timezone", new SimilarTimezoneStrategy().key());
    }
}
