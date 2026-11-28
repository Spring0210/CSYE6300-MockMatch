package com.mockmatch.session;

import com.mockmatch.model.Candidate;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.TimeSlot;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** The context object of the State pattern: a booked mock interview between two users. */
public class InterviewSession {

    /** One line of the session's audit trail. */
    public record Transition(SessionStatus from, SessionStatus to, String note, LocalDateTime at) {
        private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("HH:mm:ss");

        @Override
        public String toString() {
            return String.format("[%s] %s -> %s : %s", at.format(F), from == null ? "NEW" : from, to, note);
        }
    }

    private final String id;
    private final InterviewRequest request;
    private final Interviewer interviewer;
    private final TimeSlot slot;
    private final double matchScore;
    private final SessionEventListener listener;
    private final List<Transition> history = new ArrayList<>();
    private SessionState state;

    public InterviewSession(String id, InterviewRequest request, Interviewer interviewer, TimeSlot slot,
                            double matchScore, SessionEventListener listener) {
        this.id = Objects.requireNonNull(id);
        this.request = Objects.requireNonNull(request);
        this.interviewer = Objects.requireNonNull(interviewer);
        this.slot = Objects.requireNonNull(slot);
        this.matchScore = matchScore;
        this.listener = listener;
        this.state = new PendingConfirmationState();
        history.add(new Transition(null, state.status(), "Match proposed", LocalDateTime.now()));
    }

    // ----- actions: all delegated to the current state -----

    public void confirm() {
        state.confirm(this);
    }

    public void decline(String reason) {
        state.decline(this, reason);
    }

    public void start() {
        state.start(this);
    }

    public void complete() {
        state.complete(this);
    }

    public void cancel(String reason) {
        state.cancel(this, reason);
    }

    /** Called only by state objects. */
    void transitionTo(SessionState next, String note) {
        SessionStatus from = state.status();
        this.state = next;
        history.add(new Transition(from, next.status(), note, LocalDateTime.now()));
        if (listener != null) {
            listener.onSessionStateChanged(this, from, next.status());
        }
    }

    // ----- queries -----

    public String getId() {
        return id;
    }

    public InterviewRequest getRequest() {
        return request;
    }

    public Candidate getCandidate() {
        return request.getCandidate();
    }

    public Interviewer getInterviewer() {
        return interviewer;
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public double getMatchScore() {
        return matchScore;
    }

    public SessionStatus getStatus() {
        return state.status();
    }

    public List<Transition> getHistory() {
        return Collections.unmodifiableList(history);
    }

    @Override
    public String toString() {
        return String.format("%s %-20s %s: %s <-> %s @ %s (score %.1f)",
                id, getStatus(), request.getType(), getCandidate().getName(), interviewer.getName(), slot, matchScore);
    }
}
