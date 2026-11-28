package com.mockmatch.repository;

import com.mockmatch.model.Candidate;
import com.mockmatch.model.InterviewRequest;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.User;
import com.mockmatch.session.InterviewSession;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

/** In-memory storage for Milestone 1. Milestone 2 replaces this with file/DB persistence. */
public class PlatformRepository {
    private final Map<String, User> users = new LinkedHashMap<>();
    private final Map<String, InterviewRequest> requests = new LinkedHashMap<>();
    private final Map<String, InterviewSession> sessions = new LinkedHashMap<>();

    public void save(User user) {
        boolean emailTaken = users.values().stream()
                .anyMatch(u -> u.getEmail().equalsIgnoreCase(user.getEmail()) && !u.getId().equals(user.getId()));
        if (emailTaken) {
            throw new IllegalArgumentException("Email already registered: " + user.getEmail());
        }
        users.put(user.getId(), user);
    }

    public void save(InterviewRequest request) {
        requests.put(request.getId(), request);
    }

    public void save(InterviewSession session) {
        sessions.put(session.getId(), session);
    }

    public User user(String id) {
        return Optional.ofNullable(users.get(id.trim().toUpperCase()))
                .orElseThrow(() -> new NoSuchElementException("No user " + id));
    }

    public Candidate candidate(String id) {
        if (user(id) instanceof Candidate c) {
            return c;
        }
        throw new IllegalArgumentException(id + " is not a candidate");
    }

    public Interviewer interviewer(String id) {
        if (user(id) instanceof Interviewer i) {
            return i;
        }
        throw new IllegalArgumentException(id + " is not an interviewer");
    }

    public InterviewRequest request(String id) {
        return Optional.ofNullable(requests.get(id.trim().toUpperCase()))
                .orElseThrow(() -> new NoSuchElementException("No request " + id));
    }

    public InterviewSession session(String id) {
        return Optional.ofNullable(sessions.get(id.trim().toUpperCase()))
                .orElseThrow(() -> new NoSuchElementException("No session " + id));
    }

    public List<User> users() {
        return new ArrayList<>(users.values());
    }

    public List<Interviewer> interviewers() {
        return users.values().stream().filter(Interviewer.class::isInstance).map(Interviewer.class::cast).toList();
    }

    public List<InterviewRequest> requests() {
        return new ArrayList<>(requests.values());
    }

    public List<InterviewSession> sessions() {
        return new ArrayList<>(sessions.values());
    }
}
