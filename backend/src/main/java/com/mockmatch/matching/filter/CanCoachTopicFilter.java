package com.mockmatch.matching.filter;

public class CanCoachTopicFilter extends EligibilityFilter {
    @Override
    protected boolean passes(MatchContext ctx) {
        return ctx.candidate().canCoach(ctx.topic());
    }

    @Override
    protected String rejectionMessage(MatchContext ctx) {
        return ctx.candidate().getDisplayName() + " cannot coach " + ctx.topic();
    }
}
