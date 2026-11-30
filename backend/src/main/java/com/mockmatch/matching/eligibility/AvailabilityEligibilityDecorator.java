package com.mockmatch.matching.eligibility;

import java.time.Instant;
import java.util.List;

/** Adds shared, unbooked hours to an eligible pair. */
public final class AvailabilityEligibilityDecorator implements PartnerEligibility {
    private final PartnerEligibility wrapped;

    public AvailabilityEligibilityDecorator(PartnerEligibility wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public boolean evaluate(MatchContext ctx) {
        if (!wrapped.evaluate(ctx)) {
            return false;
        }
        List<Instant> common = ctx.schedule().commonFreeSlots(ctx.requester().getId(), ctx.candidate().getId());
        ctx.setCommonFreeSlots(common);
        if (common.isEmpty()) {
            ctx.reject("No common free time slot with " + ctx.candidate().getDisplayName());
            return false;
        }
        return true;
    }
}
