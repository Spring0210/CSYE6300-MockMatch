package com.mockmatch.matching.filter;

import java.time.Instant;
import java.util.List;

/** Last link: computes the shared free slots and passes only if there is at least one. */
public class CommonFreeSlotFilter extends EligibilityFilter {
    @Override
    protected boolean passes(MatchContext ctx) {
        List<Instant> common = ctx.schedule().commonFreeSlots(ctx.requester().getId(), ctx.candidate().getId());
        ctx.setCommonFreeSlots(common);
        return !common.isEmpty();
    }

    @Override
    protected String rejectionMessage(MatchContext ctx) {
        return "No common free time slot with " + ctx.candidate().getDisplayName();
    }
}
