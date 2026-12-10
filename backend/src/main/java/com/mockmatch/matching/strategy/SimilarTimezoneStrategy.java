package com.mockmatch.matching.strategy;

import com.mockmatch.matching.Recommendation;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/**
 * "I want a partner whose day lines up with mine." Smallest gap between the two users' UTC offsets
 * first. Ties: earliest slot, then name, then id.
 */
@Component
@Order(3)
public class SimilarTimezoneStrategy implements RankingStrategy {

    @Override
    public String key() {
        return "timezone";
    }

    @Override
    public String label() {
        return "Similar time zone";
    }

    @Override
    public String description() {
        return "Partners whose time zone is closest to yours come first";
    }

    @Override
    public Comparator<Recommendation> comparator() {
        return Comparator.comparingInt(Recommendation::timezoneGapMinutes)
                .thenComparing(Recommendation::earliestSlot)
                .thenComparing(Recommendation::displayName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Recommendation::partnerId);
    }
}
