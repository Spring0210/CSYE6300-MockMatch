package com.mockmatch.matching.filter;

import org.springframework.stereotype.Component;

/** Assembles the handlers in order: cheapest checks first, slot computation last. */
@Component
public class EligibilityChain {
    private final EligibilityFilter head;

    public EligibilityChain() {
        head = new NotSelfFilter();
        head.then(new StudentAccountFilter())
                .then(new CanCoachTopicFilter())
                .then(new ReciprocalTopicFilter())
                .then(new CommonFreeSlotFilter());
    }

    /** Runs the chain; on success {@link MatchContext#commonFreeSlots()} is filled in. */
    public boolean isEligible(MatchContext ctx) {
        return head.handle(ctx);
    }
}
