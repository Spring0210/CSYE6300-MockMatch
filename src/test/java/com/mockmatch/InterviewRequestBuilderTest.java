package com.mockmatch;

import com.mockmatch.model.Candidate;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.InterviewType;
import com.mockmatch.model.Level;
import com.mockmatch.model.RequestStatus;
import com.mockmatch.model.TimeSlot;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class InterviewRequestBuilderTest {
    private final Candidate alex = new Candidate("C-001", "Alex", "alex@x.com", Level.JUNIOR,
            Set.of("Java", "SQL"), "SDE");

    @Test
    void optionalFieldsDefaultFromCandidate() {
        InterviewRequest r = InterviewRequest.builder().id("R-1").candidate(alex).type(InterviewType.CODING)
                .preferredSlot(TimeSlot.parse("2026-12-07 19:00")).build();
        assertEquals(Level.JUNIOR, r.getTargetLevel());
        assertEquals(Set.of("java", "sql"), r.getRequiredSkills());
        assertEquals(RequestStatus.OPEN, r.getStatus());
    }

    @Test
    void explicitFieldsOverrideDefaults() {
        InterviewRequest r = InterviewRequest.builder().id("R-1").candidate(alex).type(InterviewType.SYSTEM_DESIGN)
                .targetLevel(Level.MID).skill("Kafka")
                .preferredSlot(TimeSlot.parse("2026-12-08 19:00"))
                .preferredSlot(TimeSlot.parse("2026-12-07 19:00"))
                .notes("stretch goal").build();
        assertEquals(Level.MID, r.getTargetLevel());
        assertEquals(Set.of("kafka"), r.getRequiredSkills());
        assertEquals(TimeSlot.parse("2026-12-07 19:00"), r.getPreferredSlots().first(), "slots are sorted");
    }

    @Test
    void missingRequiredFieldsAreRejected() {
        TimeSlot slot = TimeSlot.parse("2026-12-07 19:00");
        assertThrows(IllegalStateException.class,
                () -> InterviewRequest.builder().id("R-1").type(InterviewType.CODING).preferredSlot(slot).build());
        assertThrows(IllegalStateException.class,
                () -> InterviewRequest.builder().id("R-1").candidate(alex).preferredSlot(slot).build());
        assertThrows(IllegalStateException.class,
                () -> InterviewRequest.builder().id("R-1").candidate(alex).type(InterviewType.CODING).build());
        assertThrows(IllegalStateException.class,
                () -> InterviewRequest.builder().candidate(alex).type(InterviewType.CODING).preferredSlot(slot).build());
    }

    @Test
    void badTimeFormatIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> TimeSlot.parse("12/07 7pm"));
    }
}
