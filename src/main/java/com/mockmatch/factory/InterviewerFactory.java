package com.mockmatch.factory;

import com.mockmatch.model.Interviewer;
import com.mockmatch.model.User;
import com.mockmatch.util.IdGenerator;

import java.util.Set;

public class InterviewerFactory extends UserFactory {

    public InterviewerFactory(IdGenerator ids) {
        super(ids);
    }

    @Override
    protected User createUser(String id, RegistrationForm f) {
        String company = f.company() == null || f.company().isBlank() ? "Independent" : f.company().trim();
        Set<com.mockmatch.model.InterviewType> types = f.supportedTypes() == null ? Set.of() : f.supportedTypes();
        return new Interviewer(id, f.name().trim(), f.email().trim(), f.level(), f.skills(),
                company, f.yearsExperience(), types);
    }

    @Override
    protected void validateSpecific(RegistrationForm f) {
        if (f.yearsExperience() < 1) {
            throw new IllegalArgumentException("Interviewers need at least 1 year of experience");
        }
    }

    @Override
    protected String idPrefix() {
        return "I";
    }
}
