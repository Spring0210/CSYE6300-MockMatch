package com.mockmatch.matching;

import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.TimeSlot;

/** Default strategy: weighted mix of skill coverage (50%), level fit (30%) and slot preference (20%). */
public class BalancedStrategy implements MatchingStrategy {
    private static final double SKILL_WEIGHT = 0.5;
    private static final double LEVEL_WEIGHT = 0.3;
    private static final double TIME_WEIGHT = 0.2;

    @Override
    public String name() {
        return "balanced";
    }

    @Override
    public String description() {
        return "50% skills, 30% level fit, 20% slot preference";
    }

    @Override
    public double score(InterviewRequest r, Interviewer i, TimeSlot slot) {
        return 100 * (SKILL_WEIGHT * MatchMetrics.skillCoverage(r, i)
                + LEVEL_WEIGHT * MatchMetrics.levelFit(r, i)
                + TIME_WEIGHT * MatchMetrics.earliness(r, slot));
    }
}
