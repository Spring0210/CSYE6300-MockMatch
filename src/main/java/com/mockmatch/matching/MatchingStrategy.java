package com.mockmatch.matching;

import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.TimeSlot;

/**
 * <b>Strategy pattern.</b> A matching strategy decides how good a (request, interviewer, slot)
 * combination is. The mediator handles the hard eligibility rules (same slot, supported type,
 * sufficient level) and then asks the current strategy to rank what is left, so the ranking
 * policy can be swapped at runtime without touching the matching workflow.
 */
public interface MatchingStrategy {

    String name();

    String description();

    /** Higher is better. Only called for combinations that already passed eligibility checks. */
    double score(InterviewRequest request, Interviewer interviewer, TimeSlot slot);
}
