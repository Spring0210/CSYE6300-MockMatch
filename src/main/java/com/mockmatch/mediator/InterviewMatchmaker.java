package com.mockmatch.mediator;

import com.mockmatch.factory.RegistrationForm;
import com.mockmatch.factory.UserFactory;
import com.mockmatch.matching.BalancedStrategy;
import com.mockmatch.matching.MatchMetrics;
import com.mockmatch.matching.MatchProposal;
import com.mockmatch.matching.MatchingStrategy;
import com.mockmatch.model.Candidate;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.RequestStatus;
import com.mockmatch.model.TimeSlot;
import com.mockmatch.model.User;
import com.mockmatch.model.UserType;
import com.mockmatch.repository.PlatformRepository;
import com.mockmatch.session.InterviewSession;
import com.mockmatch.session.SessionEventListener;
import com.mockmatch.session.SessionStatus;
import com.mockmatch.util.IdGenerator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Concrete mediator. It also listens to session state changes to keep everything consistent. */
public class InterviewMatchmaker implements MatchmakingMediator, SessionEventListener {
    private final PlatformRepository repo;
    private final IdGenerator ids;
    private MatchingStrategy strategy;

    public InterviewMatchmaker(PlatformRepository repo, IdGenerator ids) {
        this(repo, ids, new BalancedStrategy());
    }

    public InterviewMatchmaker(PlatformRepository repo, IdGenerator ids, MatchingStrategy strategy) {
        this.repo = repo;
        this.ids = ids;
        this.strategy = Objects.requireNonNull(strategy);
    }

    // ---------------------------------------------------------------- users

    @Override
    public User register(UserType type, RegistrationForm form) {
        User user = UserFactory.forType(type, ids).register(form);
        repo.save(user);
        return user;
    }

    @Override
    public void addAvailability(String interviewerId, TimeSlot slot) {
        repo.interviewer(interviewerId).addAvailability(slot);
    }

    // ---------------------------------------------------------------- requests

    @Override
    public InterviewRequest.Builder newRequest(String candidateId) {
        Candidate c = repo.candidate(candidateId);
        return InterviewRequest.builder().candidate(c);
    }

    @Override
    public InterviewRequest submitRequest(InterviewRequest.Builder builder) {
        builder.validate(); // fail before consuming an id
        InterviewRequest request = builder.id(ids.next("R")).build();
        boolean duplicateOpen = repo.requests().stream().anyMatch(r ->
                r.getCandidate().equals(request.getCandidate())
                        && r.getType() == request.getType()
                        && r.getStatus() == RequestStatus.OPEN);
        if (duplicateOpen) {
            throw new IllegalStateException(request.getCandidate().getName()
                    + " already has an open " + request.getType() + " request");
        }
        repo.save(request);
        return request;
    }

    // ---------------------------------------------------------------- matching

    @Override
    public void setMatchingStrategy(MatchingStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy);
    }

    @Override
    public MatchingStrategy getMatchingStrategy() {
        return strategy;
    }

    @Override
    public List<MatchProposal> findMatches(String requestId, int limit) {
        InterviewRequest request = repo.request(requestId);
        if (request.getStatus() != RequestStatus.OPEN) {
            throw new IllegalStateException(requestId + " is " + request.getStatus() + ", not OPEN");
        }
        Set<TimeSlot> candidateBusy = activeSlotsOf(request.getCandidate());

        List<MatchProposal> best = new ArrayList<>();
        for (Interviewer interviewer : repo.interviewers()) {
            if (!isEligible(request, interviewer)) {
                continue;
            }
            // Score every common free slot and keep this interviewer's best one.
            request.getPreferredSlots().stream()
                    .filter(interviewer::isAvailable)
                    .filter(slot -> !candidateBusy.contains(slot))
                    .map(slot -> new MatchProposal(interviewer, slot,
                            strategy.score(request, interviewer, slot),
                            MatchMetrics.sharedSkills(request, interviewer), strategy.name()))
                    .max(Comparator.comparingDouble(MatchProposal::score))
                    .ifPresent(best::add);
        }
        return best.stream()
                .sorted(Comparator.comparingDouble(MatchProposal::score).reversed()
                        .thenComparing(p -> p.slot())
                        .thenComparing(p -> p.interviewer().getId()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /** Hard rules that no strategy may override. */
    private boolean isEligible(InterviewRequest r, Interviewer i) {
        return !r.isExcluded(i.getId())
                && i.supports(r.getType())
                && i.getLevel().canInterview(r.getTargetLevel())
                && !i.getEmail().equalsIgnoreCase(r.getCandidate().getEmail())
                && !MatchMetrics.sharedSkills(r, i).isEmpty();
    }

    private Set<TimeSlot> activeSlotsOf(Candidate c) {
        return repo.sessions().stream()
                .filter(s -> s.getCandidate().equals(c) && s.getStatus().isActive())
                .map(InterviewSession::getSlot)
                .collect(Collectors.toSet());
    }

    @Override
    public InterviewSession book(String requestId, MatchProposal proposal) {
        InterviewRequest request = repo.request(requestId);
        if (request.getStatus() != RequestStatus.OPEN) {
            throw new IllegalStateException(requestId + " is no longer open");
        }
        if (activeSlotsOf(request.getCandidate()).contains(proposal.slot())) {
            throw new IllegalStateException(request.getCandidate().getName() + " already has a session at " + proposal.slot());
        }
        proposal.interviewer().reserve(proposal.slot());
        InterviewSession session = new InterviewSession(ids.next("S"), request,
                proposal.interviewer(), proposal.slot(), proposal.score(), this);
        request.setStatus(RequestStatus.MATCHED);
        repo.save(session);
        return session;
    }

    @Override
    public Optional<InterviewSession> autoMatch(String requestId) {
        List<MatchProposal> proposals = findMatches(requestId, 1);
        return proposals.isEmpty() ? Optional.empty() : Optional.of(book(requestId, proposals.get(0)));
    }

    // ---------------------------------------------------------------- session actions

    @Override
    public void confirm(String sessionId, String interviewerId) {
        InterviewSession s = repo.session(sessionId);
        requireInterviewer(s, interviewerId);
        s.confirm();
    }

    @Override
    public void decline(String sessionId, String interviewerId, String reason) {
        InterviewSession s = repo.session(sessionId);
        requireInterviewer(s, interviewerId);
        s.decline(reason);
        s.getRequest().excludeInterviewer(s.getInterviewer().getId());
    }

    @Override
    public void start(String sessionId) {
        repo.session(sessionId).start();
    }

    @Override
    public void complete(String sessionId) {
        repo.session(sessionId).complete();
    }

    @Override
    public void cancel(String sessionId, String userId, String reason) {
        InterviewSession s = repo.session(sessionId);
        User by = repo.user(userId);
        if (!by.equals(s.getCandidate()) && !by.equals(s.getInterviewer())) {
            throw new IllegalArgumentException(by.getName() + " is not part of session " + sessionId);
        }
        s.cancel(reason + " (by " + by.getName() + ")");
    }

    private void requireInterviewer(InterviewSession s, String interviewerId) {
        if (!s.getInterviewer().getId().equalsIgnoreCase(interviewerId.trim())) {
            throw new IllegalArgumentException("Only " + s.getInterviewer().getName() + " can respond to " + s.getId());
        }
    }

    // ---------------------------------------------------------------- colleague notifications

    /** Sessions report state changes here; the mediator updates calendars and requests. */
    @Override
    public void onSessionStateChanged(InterviewSession session, SessionStatus from, SessionStatus to) {
        switch (to) {
            case CANCELLED -> {
                session.getInterviewer().release(session.getSlot());
                session.getRequest().setStatus(RequestStatus.OPEN); // candidate can be re-matched
            }
            case COMPLETED -> session.getRequest().setStatus(RequestStatus.FULFILLED);
            default -> {
                // no bookkeeping needed for other transitions in Milestone 1
            }
        }
    }
}
