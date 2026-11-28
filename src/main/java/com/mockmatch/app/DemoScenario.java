package com.mockmatch.app;

import com.mockmatch.matching.BalancedStrategy;
import com.mockmatch.matching.EarliestSlotStrategy;
import com.mockmatch.matching.MatchProposal;
import com.mockmatch.matching.MatchingStrategy;
import com.mockmatch.matching.SkillFirstStrategy;
import com.mockmatch.mediator.MatchmakingMediator;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.InterviewType;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.TimeSlot;
import com.mockmatch.repository.PlatformRepository;
import com.mockmatch.session.InterviewSession;

import java.io.PrintStream;
import java.util.List;

/** A scripted, non-interactive walkthrough that exercises every Milestone 1 pattern. */
public final class DemoScenario {
    private final PrintStream out;

    public DemoScenario(PrintStream out) {
        this.out = out;
    }

    public void run() {
        Platform platform = new Platform();
        MatchmakingMediator m = platform.mediator();
        PlatformRepository repo = platform.repository();

        header("1. FACTORY METHOD - registering users");
        DemoData.seed(m);
        repo.users().forEach(u -> out.println("  " + u));
        try {
            m.register(com.mockmatch.model.UserType.INTERVIEWER, com.mockmatch.factory.RegistrationForm.interviewer(
                    "New Grad", "newgrad@example.com", com.mockmatch.model.Level.JUNIOR,
                    java.util.Set.of("Java"), "Startup", 0, java.util.Set.of()));
        } catch (IllegalArgumentException e) {
            out.println("  Rejected by InterviewerFactory: " + e.getMessage());
        }

        header("2. BUILDER - Alex Chen creates a CODING request");
        try {
            m.submitRequest(m.newRequest("C-001").type(InterviewType.CODING));
        } catch (IllegalStateException e) {
            out.println("  Incomplete builder rejected: " + e.getMessage());
        }
        InterviewRequest alexReq = m.submitRequest(m.newRequest("C-001")
                .type(InterviewType.CODING)
                .skill("Java").skill("Algorithms")
                .preferredSlot(TimeSlot.parse("2026-12-07 19:00"))
                .preferredSlot(TimeSlot.parse("2026-12-08 19:00"))
                .preferredSlot(TimeSlot.parse("2026-12-09 20:00"))
                .notes("Preparing for new-grad backend loops"));
        out.println("  Created " + alexReq);

        header("3. STRATEGY - same request, three ranking policies");
        for (MatchingStrategy s : List.of(new SkillFirstStrategy(), new EarliestSlotStrategy(), new BalancedStrategy())) {
            m.setMatchingStrategy(s);
            out.println("  Strategy '" + s.name() + "' (" + s.description() + ")");
            m.findMatches(alexReq.getId(), 3).forEach(p -> out.println("     " + p));
        }

        header("4. MEDIATOR - booking the balanced winner");
        MatchProposal top = m.findMatches(alexReq.getId(), 1).get(0);
        Interviewer marcus = top.interviewer();
        out.println("  " + marcus.getName() + " open slots before: " + marcus.getOpenSlots());
        InterviewSession s1 = m.book(alexReq.getId(), top);
        out.println("  Booked " + s1);
        out.println("  " + marcus.getName() + " open slots after:  " + marcus.getOpenSlots()
                + "  booked: " + marcus.getBookedSlots());
        out.println("  Request status is now " + alexReq.getStatus());

        header("5. STATE - session lifecycle");
        m.confirm(s1.getId(), marcus.getId());
        out.println("  After confirm: " + s1.getStatus());
        try {
            m.complete(s1.getId());
        } catch (IllegalStateException e) {
            out.println("  Illegal action rejected by ScheduledState: " + e.getMessage());
        }
        m.start(s1.getId());
        m.complete(s1.getId());
        out.println("  Final: " + s1);
        s1.getHistory().forEach(t -> out.println("     " + t));
        out.println("  Request status is now " + alexReq.getStatus());

        header("6. MEDIATOR + STATE - decline, re-match, then cancel");
        InterviewRequest jordanReq = m.submitRequest(m.newRequest("C-003")
                .type(InterviewType.SYSTEM_DESIGN)
                .preferredSlot(TimeSlot.parse("2026-12-08 20:00"))
                .preferredSlot(TimeSlot.parse("2026-12-09 18:00")));
        out.println("  Created " + jordanReq);
        InterviewSession s2 = m.autoMatch(jordanReq.getId()).orElseThrow();
        out.println("  Auto-matched " + s2);
        m.decline(s2.getId(), s2.getInterviewer().getId(), "travelling that week");
        out.println("  " + s2.getInterviewer().getName() + " declined -> " + s2.getStatus()
                + "; slot released, request is " + jordanReq.getStatus());
        InterviewSession s3 = m.autoMatch(jordanReq.getId()).orElseThrow();
        out.println("  Re-matched (decliner excluded) " + s3);
        m.confirm(s3.getId(), s3.getInterviewer().getId());
        m.cancel(s3.getId(), "C-003", "got an onsite on the same day");
        out.println("  Jordan cancelled -> " + s3.getStatus() + "; "
                + s3.getInterviewer().getName() + " open slots: " + s3.getInterviewer().getOpenSlots());
        s3.getHistory().forEach(t -> out.println("     " + t));

        header("Summary");
        repo.sessions().forEach(s -> out.println("  " + s));
        repo.requests().forEach(r -> out.println("  " + r));
    }

    private void header(String title) {
        out.println();
        out.println("=== " + title + " " + "=".repeat(Math.max(0, 70 - title.length())));
    }
}
