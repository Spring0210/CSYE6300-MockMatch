package com.mockmatch.matching;

import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.TimeSlot;

import java.util.LinkedHashSet;
import java.util.Set;

/** Shared, side-effect-free measurements that strategies combine in different ways. Each returns 0..1. */
public final class MatchMetrics {

    private MatchMetrics() {
    }

    public static Set<String> sharedSkills(InterviewRequest r, Interviewer i) {
        Set<String> shared = new LinkedHashSet<>(r.getRequiredSkills());
        shared.retainAll(i.getSkills());
        return shared;
    }

    /** Fraction of the requested skills that the interviewer has. */
    public static double skillCoverage(InterviewRequest r, Interviewer i) {
        if (r.getRequiredSkills().isEmpty()) {
            return 1.0;
        }
        return (double) sharedSkills(r, i).size() / r.getRequiredSkills().size();
    }

    /**
     * How well the interviewer's seniority fits the target level. One level above the target is
     * ideal (they have just been through it); the same level is good; much more senior is less
     * relevant to the candidate's experience.
     */
    public static double levelFit(InterviewRequest r, Interviewer i) {
        int gap = i.getLevel().rank() - r.getTargetLevel().rank();
        return switch (gap) {
            case 1 -> 1.0;
            case 0 -> 0.85;
            case 2 -> 0.7;
            default -> gap < 0 ? 0.0 : 0.55;
        };
    }

    /** 1.0 for the candidate's earliest preferred slot, decreasing for later ones. */
    public static double earliness(InterviewRequest r, TimeSlot slot) {
        int n = r.getPreferredSlots().size();
        int index = r.getPreferredSlots().headSet(slot).size();
        return n <= 1 ? 1.0 : 1.0 - (double) index / n;
    }
}
