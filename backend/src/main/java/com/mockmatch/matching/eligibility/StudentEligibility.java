package com.mockmatch.matching.eligibility;

/** The base eligibility component accepts pairs of distinct student accounts. */
public final class StudentEligibility implements PartnerEligibility {
    @Override
    public boolean evaluate(MatchContext ctx) {
        if (ctx.requester().getId().equals(ctx.candidate().getId())) {
            ctx.reject("You cannot practise with yourself");
            return false;
        }
        if (ctx.requester().isAdmin() || ctx.candidate().isAdmin()) {
            ctx.reject("Administrator accounts cannot take part in practice sessions");
            return false;
        }
        return true;
    }
}
