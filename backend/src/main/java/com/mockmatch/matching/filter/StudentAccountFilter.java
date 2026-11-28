package com.mockmatch.matching.filter;

/** Administrators never appear as practice partners. */
public class StudentAccountFilter extends EligibilityFilter {
    @Override
    protected boolean passes(MatchContext ctx) {
        return !ctx.candidate().isAdmin() && !ctx.requester().isAdmin();
    }

    @Override
    protected String rejectionMessage(MatchContext ctx) {
        return "Administrator accounts cannot take part in practice sessions";
    }
}
