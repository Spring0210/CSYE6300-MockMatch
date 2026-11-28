package com.mockmatch;

import com.mockmatch.model.Candidate;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.InterviewType;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.Level;
import com.mockmatch.model.TimeSlot;
import com.mockmatch.session.InterviewSession;
import com.mockmatch.session.InvalidTransitionException;
import com.mockmatch.session.SessionStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SessionStateTest {
    private final List<String> events = new ArrayList<>();

    private InterviewSession newSession() {
        Candidate c = new Candidate("C-1", "Alex", "a@x.com", Level.JUNIOR, Set.of("Java"), "SDE");
        Interviewer i = new Interviewer("I-1", "Pat", "p@x.com", Level.SENIOR, Set.of("Java"), "Acme", 5, Set.of());
        TimeSlot slot = TimeSlot.parse("2026-12-07 19:00");
        InterviewRequest r = InterviewRequest.builder().id("R-1").candidate(c).type(InterviewType.CODING)
                .preferredSlot(slot).build();
        return new InterviewSession("S-1", r, i, slot, 80, (s, from, to) -> events.add(from + "->" + to));
    }

    @Test
    void happyPath() {
        InterviewSession s = newSession();
        assertEquals(SessionStatus.PENDING_CONFIRMATION, s.getStatus());
        s.confirm();
        assertEquals(SessionStatus.SCHEDULED, s.getStatus());
        s.start();
        assertEquals(SessionStatus.IN_PROGRESS, s.getStatus());
        s.complete();
        assertEquals(SessionStatus.COMPLETED, s.getStatus());
        assertEquals(4, s.getHistory().size());
        assertEquals(List.of("PENDING_CONFIRMATION->SCHEDULED", "SCHEDULED->IN_PROGRESS", "IN_PROGRESS->COMPLETED"), events);
    }

    @Test
    void illegalTransitionsAreRejectedAndStateUnchanged() {
        InterviewSession s = newSession();
        assertThrows(InvalidTransitionException.class, s::start);
        assertThrows(InvalidTransitionException.class, s::complete);
        s.confirm();
        assertThrows(InvalidTransitionException.class, s::confirm);
        assertThrows(InvalidTransitionException.class, () -> s.decline("late"));
        s.start();
        assertThrows(InvalidTransitionException.class, () -> s.cancel("too late"));
        assertEquals(SessionStatus.IN_PROGRESS, s.getStatus());
    }

    @Test
    void declineAndCancelLeadToTerminalCancelledState() {
        InterviewSession declined = newSession();
        declined.decline("busy");
        assertEquals(SessionStatus.CANCELLED, declined.getStatus());
        assertThrows(InvalidTransitionException.class, declined::confirm);

        InterviewSession cancelled = newSession();
        cancelled.confirm();
        cancelled.cancel("sick");
        assertEquals(SessionStatus.CANCELLED, cancelled.getStatus());
        assertThrows(InvalidTransitionException.class, cancelled::start);
    }

    @Test
    void completedIsTerminal() {
        InterviewSession s = newSession();
        s.confirm();
        s.start();
        s.complete();
        assertThrows(InvalidTransitionException.class, () -> s.cancel("oops"));
        assertThrows(InvalidTransitionException.class, s::start);
    }
}
