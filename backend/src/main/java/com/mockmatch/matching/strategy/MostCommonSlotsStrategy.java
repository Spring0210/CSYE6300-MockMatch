package com.mockmatch.matching.strategy;

import com.mockmatch.matching.Recommendation;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/** "I want a flexible partner I can practise with regularly." Ties: earliest slot, then name. */
@Component
@Order(2)
public class MostCommonSlotsStrategy implements RankingStrategy {

    @Override
    public String key() {
        return "most-slots";
    }

    @Override
    public String label() {
        return "Most common slots";
    }

    @Override
    public String description() {
        return "Partners who share the most free time with you come first";
    }

    @Override
    public Comparator<Recommendation> comparator() {
        return Comparator.comparingInt(Recommendation::commonSlotCount).reversed()
                .thenComparing(Recommendation::earliestSlot)
                .thenComparing(Recommendation::displayName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Recommendation::partnerId);
    }
}
