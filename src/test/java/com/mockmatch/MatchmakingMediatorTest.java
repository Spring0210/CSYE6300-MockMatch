package com.mockmatch;

import com.mockmatch.matching.MatchProposal;
import com.mockmatch.mediator.MatchmakingMediator;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.InterviewType;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.RequestStatus;
import com.mockmatch.model.TimeSlot;
import com.mockmatch.session.InterviewSession;
import com.mockmatch.session.SessionStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MatchmakingMediatorTest {
    private final TestFixtures fx = new TestFixtures();
    private final MatchmakingMediator m = fx.platform.mediator();

    @Test
    void bookingReservesSlotAndMarksRequestMatched() {
        InterviewRequest r = fx.alexCodingRequest();
        MatchProposal p = m.findMatches(r.getId(), 1).get(0);
        Interviewer i = p.interviewer();
        InterviewSession s = m.book(r.getId(), p);

        assertEquals(SessionStatus.PENDING_CONFIRMATION, s.getStatus());
        assertFalse(i.isAvailable(p.slot()));
        assertTrue(i.getBookedSlots().contains(p.slot()));
        assertEquals(RequestStatus.MATCHED, r.getStatus());
        assertThrows(IllegalStateException.class, () -> m.findMatches(r.getId(), 1), "matched request is not open");
    }

    @Test
    void cancellationReleasesSlotAndReopensRequest() {
        InterviewRequest r = fx.alexCodingRequest();
        InterviewSession s = m.autoMatch(r.getId()).orElseThrow();
        m.confirm(s.getId(), s.getInterviewer().getId());
        m.cancel(s.getId(), "C-001", "conflict");

        assertEquals(SessionStatus.CANCELLED, s.getStatus());
        assertTrue(s.getInterviewer().isAvailable(s.getSlot()));
        assertEquals(RequestStatus.OPEN, r.getStatus());
    }

    @Test
    void completionFulfilsRequest() {
        InterviewRequest r = fx.alexCodingRequest();
        InterviewSession s = m.autoMatch(r.getId()).orElseThrow();
        m.confirm(s.getId(), s.getInterviewer().getId());
        m.start(s.getId());
        m.complete(s.getId());
        assertEquals(RequestStatus.FULFILLED, r.getStatus());
    }

    @Test
    void declinedInterviewerIsNotProposedAgain() {
        InterviewRequest r = fx.jordanSystemDesignRequest();
        InterviewSession first = m.autoMatch(r.getId()).orElseThrow();
        assertEquals("Elena Garcia", first.getInterviewer().getName());
        m.decline(first.getId(), first.getInterviewer().getId(), "travel");

        assertTrue(first.getInterviewer().isAvailable(first.getSlot()), "slot released");
        assertTrue(m.findMatches(r.getId(), 10).stream().noneMatch(p -> p.interviewer() == first.getInterviewer()));
        assertEquals("Priya Raman", m.autoMatch(r.getId()).orElseThrow().getInterviewer().getName());
    }

    @Test
    void onlyTheAssignedInterviewerCanConfirm() {
        InterviewSession s = m.autoMatch(fx.alexCodingRequest().getId()).orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> m.confirm(s.getId(), "I-003"));
        assertEquals(SessionStatus.PENDING_CONFIRMATION, s.getStatus());
    }

    @Test
    void outsidersCannotCancel() {
        InterviewSession s = m.autoMatch(fx.alexCodingRequest().getId()).orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> m.cancel(s.getId(), "C-002", "prank"));
    }

    @Test
    void candidateCannotBeDoubleBookedInSameSlot() {
        InterviewRequest coding = fx.alexCodingRequest();
        InterviewSession s = m.autoMatch(coding.getId()).orElseThrow(); // Marcus @ 12-07 19:00
        InterviewRequest behavioral = m.submitRequest(m.newRequest("C-001").type(InterviewType.BEHAVIORAL)
                .skill("Java").preferredSlot(s.getSlot()));
        // Priya still has 12-07 19:00 open, but Alex is busy then.
        assertTrue(m.findMatches(behavioral.getId(), 10).isEmpty());
    }

    @Test
    void duplicateOpenRequestOfSameTypeIsRejected() {
        fx.alexCodingRequest();
        assertThrows(IllegalStateException.class, fx::alexCodingRequest);
    }

    @Test
    void cannotAddAvailabilityOverABookedSlot() {
        InterviewSession s = m.autoMatch(fx.alexCodingRequest().getId()).orElseThrow();
        assertThrows(IllegalStateException.class,
                () -> m.addAvailability(s.getInterviewer().getId(), TimeSlot.parse("2026-12-07 19:00")));
    }
}
