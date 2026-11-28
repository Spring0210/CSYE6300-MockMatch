package com.mockmatch.matching.filter;

/**
 * <b>Chain of Responsibility pattern.</b> Each handler checks one eligibility rule. If the rule
 * fails, the handler records why and stops the chain; otherwise it passes the context on to the
 * next handler. New rules (e.g. "blocked users" in Milestone 2) are added as new handlers without
 * touching the existing ones or the matching service.
 */
public abstract class EligibilityFilter {
    private EligibilityFilter next;

    /** Links the next handler and returns it, so chains read left to right: a.then(b).then(c). */
    public EligibilityFilter then(EligibilityFilter next) {
        this.next = next;
        return next;
    }

    public final boolean handle(MatchContext ctx) {
        if (!passes(ctx)) {
            ctx.reject(rejectionMessage(ctx));
            return false;
        }
        return next == null || next.handle(ctx);
    }

    protected abstract boolean passes(MatchContext ctx);

    protected abstract String rejectionMessage(MatchContext ctx);
}
