package com.mockmatch.mediator;

import com.mockmatch.factory.RegistrationForm;
import com.mockmatch.matching.MatchProposal;
import com.mockmatch.matching.MatchingStrategy;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.TimeSlot;
import com.mockmatch.model.User;
import com.mockmatch.model.UserType;
import com.mockmatch.session.InterviewSession;

import java.util.List;
import java.util.Optional;

/**
 * <b>Mediator pattern.</b> Candidates, interviewers, requests and sessions never reference or
 * modify each other directly. Every interaction ("find me an interviewer", "I accept",
 * "cancel this") goes through the mediator, which owns the coordination rules: availability
 * reservation, double-booking prevention, request status and slot release on cancellation.
 */
public interface MatchmakingMediator {

    User register(UserType type, RegistrationForm form);

    void addAvailability(String interviewerId, TimeSlot slot);

    /** Returns a builder pre-filled with the candidate; pass it back to {@link #submitRequest}. */
    InterviewRequest.Builder newRequest(String candidateId);

    InterviewRequest submitRequest(InterviewRequest.Builder builder);

    void setMatchingStrategy(MatchingStrategy strategy);

    MatchingStrategy getMatchingStrategy();

    /** Ranked proposals (best first) for an open request, at most one per interviewer. */
    List<MatchProposal> findMatches(String requestId, int limit);

    /** Books a specific proposal: reserves the slot and creates a PENDING_CONFIRMATION session. */
    InterviewSession book(String requestId, MatchProposal proposal);

    /** Finds and books the best proposal, if any. */
    Optional<InterviewSession> autoMatch(String requestId);

    void confirm(String sessionId, String interviewerId);

    void decline(String sessionId, String interviewerId, String reason);

    void start(String sessionId);

    void complete(String sessionId);

    void cancel(String sessionId, String userId, String reason);
}
