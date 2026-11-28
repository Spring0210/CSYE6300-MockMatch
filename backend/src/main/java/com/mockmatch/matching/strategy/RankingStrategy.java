package com.mockmatch.matching.strategy;

import com.mockmatch.matching.Recommendation;

import java.util.Comparator;

/**
 * <b>Strategy pattern.</b> Eligibility is decided once by the filter chain; a ranking strategy only
 * decides the <i>order</i> of the eligible partners. The user switches strategies at runtime on the
 * recommendations page, and new strategies are picked up automatically as Spring beans.
 */
public interface RankingStrategy {

    /** Stable identifier used in the API, e.g. "earliest". */
    String key();

    String label();

    String description();

    Comparator<Recommendation> comparator();
}
