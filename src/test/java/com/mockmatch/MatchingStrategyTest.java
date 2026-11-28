package com.mockmatch;

import com.mockmatch.matching.BalancedStrategy;
import com.mockmatch.matching.EarliestSlotStrategy;
import com.mockmatch.matching.MatchProposal;
import com.mockmatch.matching.SkillFirstStrategy;
import com.mockmatch.mediator.MatchmakingMediator;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.InterviewType;
import com.mockmatch.model.TimeSlot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MatchingStrategyTest {
    private final TestFixtures fx = new TestFixtures();
    private final MatchmakingMediator m = fx.platform.mediator();

    private String winner(InterviewRequest r) {
        return m.findMatches(r.getId(), 1).get(0).interviewer().getName();
    }

    @Test
    void swappingStrategyChangesTheWinner() {
        InterviewRequest r = fx.alexCodingRequest();
        m.setMatchingStrategy(new SkillFirstStrategy());
        assertEquals("Wei Zhang", winner(r));
        m.setMatchingStrategy(new EarliestSlotStrategy());
        assertEquals("Priya Raman", winner(r));
        m.setMatchingStrategy(new BalancedStrategy());
        assertEquals("Marcus Lee", winner(r));
    }

    @Test
    void proposalsAreSortedAndOnePerInterviewer() {
        List<MatchProposal> ps = m.findMatches(fx.alexCodingRequest().getId(), 10);
        assertEquals(3, ps.size());
        for (int i = 1; i < ps.size(); i++) {
            assertTrue(ps.get(i - 1).score() >= ps.get(i).score());
        }
        assertEquals(ps.size(), ps.stream().map(p -> p.interviewer().getId()).distinct().count());
    }

    @Test
    void hardEligibilityRulesApplyToEveryStrategy() {
        // Jordan is SENIOR and wants SYSTEM_DESIGN: Marcus (MID) and Wei (CODING only) are never eligible.
        InterviewRequest r = fx.jordanSystemDesignRequest();
        for (var s : List.of(new SkillFirstStrategy(), new EarliestSlotStrategy(), new BalancedStrategy())) {
            m.setMatchingStrategy(s);
            List<String> names = m.findMatches(r.getId(), 10).stream().map(p -> p.interviewer().getName()).toList();
            assertFalse(names.contains("Marcus Lee"));
            assertFalse(names.contains("Wei Zhang"));
        }
    }

    @Test
    void noSharedSkillMeansNoProposal() {
        InterviewRequest r = m.submitRequest(m.newRequest("C-002").type(InterviewType.CODING)
                .skill("Rust").preferredSlot(TimeSlot.parse("2026-12-07 19:00")));
        assertTrue(m.findMatches(r.getId(), 10).isEmpty());
        assertTrue(m.autoMatch(r.getId()).isEmpty());
    }
}
