package com.mockmatch.matching.eligibility;

/**
 * <b>Decorator.</b> Rejects a candidate when either student has blocked the other. The message is
 * deliberately neutral: it does not say who blocked whom.
 */
public final class BlockedPartnerEligibilityDecorator implements PartnerEligibility {
    private final PartnerEligibility wrapped;

    public BlockedPartnerEligibilityDecorator(PartnerEligibility wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public boolean evaluate(MatchContext ctx) {
        if (!wrapped.evaluate(ctx)) {
            return false;
        }
        if (ctx.blockedPartnerIds().contains(ctx.candidate().getId())) {
            ctx.reject("You can't practise with " + ctx.candidate().getDisplayName() + " right now");
            return false;
        }
        return true;
    }
}
