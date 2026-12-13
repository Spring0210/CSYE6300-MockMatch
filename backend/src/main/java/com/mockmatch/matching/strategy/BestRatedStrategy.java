package com.mockmatch.matching.strategy;

import com.mockmatch.matching.Recommendation;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/** Compare full averages, leaving rounding to the UI. Unrated partners still appear. */
@Component
@Order(4)
public class BestRatedStrategy implements RankingStrategy {
    @Override
    public String key() {
        return "best-rated";
    }

    @Override
    public String label() {
        return "Best rated";
    }

    @Override
    public String description() {
        return "Highest average rating first, followed by partners with no ratings";
    }

    @Override
    public Comparator<Recommendation> comparator() {
        return Comparator.comparing(Recommendation::averageRating, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Recommendation::earliestSlot)
                .thenComparing(Recommendation::displayName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Recommendation::partnerId);
    }
}
