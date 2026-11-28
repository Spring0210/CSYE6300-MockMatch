package com.mockmatch.app;

import com.mockmatch.factory.RegistrationForm;
import com.mockmatch.mediator.MatchmakingMediator;
import com.mockmatch.model.InterviewType;
import com.mockmatch.model.Level;
import com.mockmatch.model.TimeSlot;
import com.mockmatch.model.UserType;

import java.util.Set;

/** Sample users and availability so the platform is usable immediately. */
public final class DemoData {

    private DemoData() {
    }

    public static void seed(MatchmakingMediator m) {
        // Interviewers -> I-001 .. I-004
        m.register(UserType.INTERVIEWER, RegistrationForm.interviewer("Priya Raman", "priya@example.com",
                Level.SENIOR, Set.of("Java", "Spring", "System Design", "SQL"), "Amazon", 7,
                Set.of(InterviewType.CODING, InterviewType.SYSTEM_DESIGN)));
        m.register(UserType.INTERVIEWER, RegistrationForm.interviewer("Marcus Lee", "marcus@example.com",
                Level.MID, Set.of("Python", "Algorithms", "SQL"), "Google", 4,
                Set.of(InterviewType.CODING, InterviewType.BEHAVIORAL)));
        m.register(UserType.INTERVIEWER, RegistrationForm.interviewer("Elena Garcia", "elena@example.com",
                Level.STAFF, Set.of("Distributed Systems", "Java", "Kafka", "System Design"), "Netflix", 12,
                Set.of(InterviewType.SYSTEM_DESIGN, InterviewType.BEHAVIORAL)));
        m.register(UserType.INTERVIEWER, RegistrationForm.interviewer("Wei Zhang", "wei@example.com",
                Level.STAFF, Set.of("Java", "Algorithms", "React"), "Microsoft", 10,
                Set.of(InterviewType.CODING)));

        // Candidates -> C-001 .. C-003
        m.register(UserType.CANDIDATE, RegistrationForm.candidate("Alex Chen", "alex@example.com",
                Level.JUNIOR, Set.of("Java", "Algorithms", "SQL"), "Backend SDE"));
        m.register(UserType.CANDIDATE, RegistrationForm.candidate("Sam Patel", "sam@example.com",
                Level.MID, Set.of("Python", "Algorithms"), "Data Engineer"));
        m.register(UserType.CANDIDATE, RegistrationForm.candidate("Jordan Kim", "jordan@example.com",
                Level.SENIOR, Set.of("Java", "System Design", "Kafka", "Distributed Systems"),
                "Senior Backend Engineer"));

        // Availability (week of 2026-12-07)
        m.addAvailability("I-001", TimeSlot.parse("2026-12-07 19:00"));
        m.addAvailability("I-001", TimeSlot.parse("2026-12-08 20:00"));
        m.addAvailability("I-001", TimeSlot.parse("2026-12-09 18:00"));
        m.addAvailability("I-002", TimeSlot.parse("2026-12-07 19:00"));
        m.addAvailability("I-002", TimeSlot.parse("2026-12-10 18:00"));
        m.addAvailability("I-003", TimeSlot.parse("2026-12-08 20:00"));
        m.addAvailability("I-003", TimeSlot.parse("2026-12-11 19:00"));
        m.addAvailability("I-004", TimeSlot.parse("2026-12-09 20:00"));
    }
}
