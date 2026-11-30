package com.mockmatch.matching.strategy;

import com.mockmatch.matching.Recommendation;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/** "I want to practise as soon as possible." Ties: more common slots, then name. */
@Component
@Order(1)
public class EarliestAvailableStrategy implements RankingStrategy {

    @Override
    public String key() {
        return "earliest";
    }

    @Override
    public String label() {
        return "Earliest available";
    }

    @Override
    public String description() {
        return "Partners you can meet soonest come first";
    }

    @Override
    public Comparator<Recommendation> comparator() {
        return Comparator.comparing(Recommendation::earliestSlot)
                .thenComparing(Comparator.comparingInt(Recommendation::commonSlotCount).reversed())
                .thenComparing(Recommendation::displayName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Recommendation::partnerId);
    }
}
