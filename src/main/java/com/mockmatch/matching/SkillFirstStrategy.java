package com.mockmatch.matching;

import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.TimeSlot;

/** Prefers the interviewer whose skills cover the most of the request; earlier slots only break ties. */
public class SkillFirstStrategy implements MatchingStrategy {

    @Override
    public String name() {
        return "skill-first";
    }

    @Override
    public String description() {
        return "Best skill coverage wins; earliest slot breaks ties";
    }

    @Override
    public double score(InterviewRequest r, Interviewer i, TimeSlot slot) {
        return 100 * MatchMetrics.skillCoverage(r, i) + MatchMetrics.earliness(r, slot);
    }
}
