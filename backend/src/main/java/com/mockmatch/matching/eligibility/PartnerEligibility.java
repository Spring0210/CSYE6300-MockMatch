package com.mockmatch.matching.eligibility;

/** Evaluates one pair and records the match details or the reason for rejection. */
public interface PartnerEligibility {
    boolean evaluate(MatchContext ctx);
}
