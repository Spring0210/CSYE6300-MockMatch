package com.mockmatch.matching;

import com.mockmatch.model.Interviewer;
import com.mockmatch.model.TimeSlot;

import java.util.Set;

/** One ranked suggestion produced by the mediator for a request. */
public record MatchProposal(Interviewer interviewer, TimeSlot slot, double score,
                            Set<String> sharedSkills, String strategyName) {

    @Override
    public String toString() {
        return String.format("%-6.1f %s %-14s @ %s  shared=%s  (%s, %s)",
                score, interviewer.getId(), interviewer.getName(), slot, sharedSkills,
                interviewer.getLevel(), interviewer.getCompany());
    }
}
