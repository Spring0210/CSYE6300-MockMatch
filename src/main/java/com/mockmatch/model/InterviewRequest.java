package com.mockmatch.model;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * A candidate's request for a mock interview.
 *
 * <p><b>Builder pattern:</b> a request has two required fields (candidate, type) and several
 * optional ones (skills, target level, preferred slots, notes). The builder gives a readable,
 * step-by-step construction API and validates the whole object once in {@link Builder#build()},
 * so an InterviewRequest can never exist in a half-initialised state.</p>
 */
public final class InterviewRequest {
    private final String id;
    private final Candidate candidate;
    private final InterviewType type;
    private final Level targetLevel;
    private final Set<String> requiredSkills;
    private final NavigableSet<TimeSlot> preferredSlots;
    private final String notes;
    private final Set<String> excludedInterviewerIds = new LinkedHashSet<>();
    private RequestStatus status = RequestStatus.OPEN;

    private InterviewRequest(Builder b) {
        this.id = b.id;
        this.candidate = b.candidate;
        this.type = b.type;
        this.targetLevel = b.targetLevel != null ? b.targetLevel : b.candidate.getLevel();
        this.requiredSkills = User.normalize(b.requiredSkills.isEmpty() ? b.candidate.getSkills() : b.requiredSkills);
        this.preferredSlots = new TreeSet<>(b.preferredSlots);
        this.notes = b.notes;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getId() {
        return id;
    }

    public Candidate getCandidate() {
        return candidate;
    }

    public InterviewType getType() {
        return type;
    }

    public Level getTargetLevel() {
        return targetLevel;
    }

    public Set<String> getRequiredSkills() {
        return Collections.unmodifiableSet(requiredSkills);
    }

    public NavigableSet<TimeSlot> getPreferredSlots() {
        return Collections.unmodifiableNavigableSet(preferredSlots);
    }

    public String getNotes() {
        return notes;
    }

    /** Interviewers who declined this request are never proposed for it again. */
    public void excludeInterviewer(String interviewerId) {
        excludedInterviewerIds.add(interviewerId);
    }

    public boolean isExcluded(String interviewerId) {
        return excludedInterviewerIds.contains(interviewerId);
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = Objects.requireNonNull(status);
    }

    @Override
    public String toString() {
        return String.format("%s by %s [%s] %s level=%s skills=%s slots=%s%s",
                id, candidate.getName(), status, type, targetLevel, requiredSkills, preferredSlots,
                notes == null || notes.isBlank() ? "" : " notes=\"" + notes + "\"");
    }

    public static final class Builder {
        private String id;
        private Candidate candidate;
        private InterviewType type;
        private Level targetLevel;
        private final Set<String> requiredSkills = new LinkedHashSet<>();
        private final Set<TimeSlot> preferredSlots = new TreeSet<>();
        private String notes = "";

        private Builder() {
        }

        /** Assigned by the mediator once the request is known to be valid. */
        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder candidate(Candidate candidate) {
            this.candidate = candidate;
            return this;
        }

        public Builder type(InterviewType type) {
            this.type = type;
            return this;
        }

        public Builder targetLevel(Level level) {
            this.targetLevel = level;
            return this;
        }

        public Builder skill(String skill) {
            this.requiredSkills.add(skill);
            return this;
        }

        public Builder skills(Set<String> skills) {
            this.requiredSkills.addAll(skills);
            return this;
        }

        public Builder preferredSlot(TimeSlot slot) {
            this.preferredSlots.add(slot);
            return this;
        }

        public Builder notes(String notes) {
            this.notes = notes;
            return this;
        }

        /** Checks the business rules without creating the object. */
        public Builder validate() {
            if (candidate == null) {
                throw new IllegalStateException("An interview request needs a candidate");
            }
            if (type == null) {
                throw new IllegalStateException("An interview request needs an interview type");
            }
            if (preferredSlots.isEmpty()) {
                throw new IllegalStateException("An interview request needs at least one preferred time slot");
            }
            return this;
        }

        public InterviewRequest build() {
            validate();
            if (id == null || id.isBlank()) {
                throw new IllegalStateException("An interview request needs an id");
            }
            return new InterviewRequest(this);
        }
    }
}
