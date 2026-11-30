package com.mockmatch.matching.filter;

/** The requester must also be able to interview the candidate when they swap roles. */
public class ReciprocalTopicFilter extends EligibilityFilter {
    @Override
    protected boolean passes(MatchContext ctx) {
        return !ctx.topicsToCoachInReturn().isEmpty();
    }

    @Override
    protected String rejectionMessage(MatchContext ctx) {
        return "You cannot coach a topic " + ctx.candidate().getDisplayName() + " wants to practise";
    }
}
