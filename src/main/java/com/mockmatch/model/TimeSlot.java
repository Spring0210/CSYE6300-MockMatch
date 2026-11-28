package com.mockmatch.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/**
 * A fixed-length block of time (default 60 minutes). Two slots are "the same"
 * when they start at the same minute, which keeps matching simple for Milestone 1.
 */
public final class TimeSlot implements Comparable<TimeSlot> {
    public static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public static final int DEFAULT_MINUTES = 60;

    private final LocalDateTime start;
    private final int minutes;

    public TimeSlot(LocalDateTime start, int minutes) {
        this.start = Objects.requireNonNull(start, "start").withSecond(0).withNano(0);
        if (minutes <= 0) {
            throw new IllegalArgumentException("Slot length must be positive");
        }
        this.minutes = minutes;
    }

    public static TimeSlot of(LocalDateTime start) {
        return new TimeSlot(start, DEFAULT_MINUTES);
    }

    /** Parses "yyyy-MM-dd HH:mm" into a default-length slot. */
    public static TimeSlot parse(String text) {
        try {
            return of(LocalDateTime.parse(text.trim(), FORMAT));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid time '" + text + "'. Use yyyy-MM-dd HH:mm", e);
        }
    }

    public LocalDateTime start() {
        return start;
    }

    public LocalDateTime end() {
        return start.plusMinutes(minutes);
    }

    public int minutes() {
        return minutes;
    }

    @Override
    public int compareTo(TimeSlot other) {
        return start.compareTo(other.start);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TimeSlot)) return false;
        TimeSlot t = (TimeSlot) o;
        return start.equals(t.start) && minutes == t.minutes;
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, minutes);
    }

    @Override
    public String toString() {
        return start.format(FORMAT) + " (" + minutes + "m)";
    }
}
