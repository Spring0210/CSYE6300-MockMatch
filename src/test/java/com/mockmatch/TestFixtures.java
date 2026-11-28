package com.mockmatch;

import com.mockmatch.app.DemoData;
import com.mockmatch.app.Platform;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.InterviewType;
import com.mockmatch.model.TimeSlot;

/** Seeded platform plus Alex Chen's standard CODING request. */
public final class TestFixtures {
    public final Platform platform = new Platform();

    public TestFixtures() {
        DemoData.seed(platform.mediator());
    }

    public InterviewRequest alexCodingRequest() {
        return platform.mediator().submitRequest(platform.mediator().newRequest("C-001")
                .type(InterviewType.CODING)
                .skill("Java").skill("Algorithms")
                .preferredSlot(TimeSlot.parse("2026-12-07 19:00"))
                .preferredSlot(TimeSlot.parse("2026-12-08 19:00"))
                .preferredSlot(TimeSlot.parse("2026-12-09 20:00")));
    }

    public InterviewRequest jordanSystemDesignRequest() {
        return platform.mediator().submitRequest(platform.mediator().newRequest("C-003")
                .type(InterviewType.SYSTEM_DESIGN)
                .preferredSlot(TimeSlot.parse("2026-12-08 20:00"))
                .preferredSlot(TimeSlot.parse("2026-12-09 18:00")));
    }
}
