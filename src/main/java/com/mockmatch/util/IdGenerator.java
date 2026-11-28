package com.mockmatch.util;

import java.util.HashMap;
import java.util.Map;

/** Produces readable sequential ids such as C-001, I-002, R-003, S-004. */
public final class IdGenerator {
    private final Map<String, Integer> counters = new HashMap<>();

    public synchronized String next(String prefix) {
        int n = counters.merge(prefix, 1, Integer::sum);
        return String.format("%s-%03d", prefix, n);
    }
}
