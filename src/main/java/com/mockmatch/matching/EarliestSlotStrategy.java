package com.mockmatch.matching;

import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.TimeSlot;

/** For candidates who need an interview as soon as possible; skill coverage only breaks ties. */
public class EarliestSlotStrategy implements MatchingStrategy {

    @Override
    public String name() {
        return "earliest-slot";
    }

    @Override
    public String description() {
        return "Earliest preferred slot wins; skill coverage breaks ties";
    }

    @Override
    public double score(InterviewRequest r, Interviewer i, TimeSlot slot) {
        return 100 * MatchMetrics.earliness(r, slot) + MatchMetrics.skillCoverage(r, i);
    }
}
