package com.mockmatch.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.NavigableSet;
import java.util.Set;
import java.util.TreeSet;

/** A user who volunteers time to run mock interviews. Owns a set of open time slots. */
public class Interviewer extends User {
    private final String company;
    private final int yearsExperience;
    private final Set<InterviewType> supportedTypes;
    private final NavigableSet<TimeSlot> openSlots = new TreeSet<>();
    private final NavigableSet<TimeSlot> bookedSlots = new TreeSet<>();

    public Interviewer(String id, String name, String email, Level level, Set<String> skills,
                       String company, int yearsExperience, Set<InterviewType> supportedTypes) {
        super(id, name, email, level, skills);
        this.company = company;
        this.yearsExperience = yearsExperience;
        this.supportedTypes = supportedTypes.isEmpty()
                ? EnumSet.allOf(InterviewType.class)
                : EnumSet.copyOf(supportedTypes);
    }

    public String getCompany() {
        return company;
    }

    public int getYearsExperience() {
        return yearsExperience;
    }

    public Set<InterviewType> getSupportedTypes() {
        return Collections.unmodifiableSet(supportedTypes);
    }

    public boolean supports(InterviewType type) {
        return supportedTypes.contains(type);
    }

    public void addAvailability(TimeSlot slot) {
        if (bookedSlots.contains(slot)) {
            throw new IllegalStateException(slot + " is already booked");
        }
        openSlots.add(slot);
    }

    public boolean isAvailable(TimeSlot slot) {
        return openSlots.contains(slot);
    }

    /** Moves a slot from open to booked. Called only by the mediator when a session is proposed. */
    public void reserve(TimeSlot slot) {
        if (!openSlots.remove(slot)) {
            throw new IllegalStateException(getName() + " is not available at " + slot);
        }
        bookedSlots.add(slot);
    }

    /** Returns a booked slot to the open pool (e.g. after a cancellation). */
    public void release(TimeSlot slot) {
        if (bookedSlots.remove(slot)) {
            openSlots.add(slot);
        }
    }

    public NavigableSet<TimeSlot> getOpenSlots() {
        return Collections.unmodifiableNavigableSet(openSlots);
    }

    public NavigableSet<TimeSlot> getBookedSlots() {
        return Collections.unmodifiableNavigableSet(bookedSlots);
    }

    @Override
    public UserType getType() {
        return UserType.INTERVIEWER;
    }

    @Override
    public String toString() {
        return super.toString() + String.format(" company=%s yoe=%d types=%s open=%d booked=%d",
                company, yearsExperience, supportedTypes, openSlots.size(), bookedSlots.size());
    }
}
