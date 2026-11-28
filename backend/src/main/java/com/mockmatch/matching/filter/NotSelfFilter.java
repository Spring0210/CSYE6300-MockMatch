package com.mockmatch.matching.filter;

public class NotSelfFilter extends EligibilityFilter {
    @Override
    protected boolean passes(MatchContext ctx) {
        return !ctx.requester().getId().equals(ctx.candidate().getId());
    }

    @Override
    protected String rejectionMessage(MatchContext ctx) {
        return "You cannot practise with yourself";
    }
}
