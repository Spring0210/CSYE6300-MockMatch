package com.mockmatch.factory;

import com.mockmatch.model.Candidate;
import com.mockmatch.model.User;
import com.mockmatch.util.IdGenerator;

public class CandidateFactory extends UserFactory {

    public CandidateFactory(IdGenerator ids) {
        super(ids);
    }

    @Override
    protected User createUser(String id, RegistrationForm f) {
        return new Candidate(id, f.name().trim(), f.email().trim(), f.level(), f.skills(), f.targetRole().trim());
    }

    @Override
    protected void validateSpecific(RegistrationForm f) {
        if (f.targetRole() == null || f.targetRole().isBlank()) {
            throw new IllegalArgumentException("Candidates must state a target role");
        }
    }

    @Override
    protected String idPrefix() {
        return "C";
    }
}
