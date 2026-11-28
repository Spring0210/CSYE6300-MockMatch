package com.mockmatch.factory;

import com.mockmatch.model.InterviewType;
import com.mockmatch.model.Level;

import java.util.Set;

/**
 * Raw sign-up data typed in by a user. Fields that only apply to one user type
 * (targetRole for candidates; company / yearsExperience / supportedTypes for interviewers)
 * are ignored by the other factory.
 */
public record RegistrationForm(
        String name,
        String email,
        Level level,
        Set<String> skills,
        String targetRole,
        String company,
        int yearsExperience,
        Set<InterviewType> supportedTypes) {

    public static RegistrationForm candidate(String name, String email, Level level,
                                             Set<String> skills, String targetRole) {
        return new RegistrationForm(name, email, level, skills, targetRole, null, 0, Set.of());
    }

    public static RegistrationForm interviewer(String name, String email, Level level, Set<String> skills,
                                               String company, int yearsExperience,
                                               Set<InterviewType> supportedTypes) {
        return new RegistrationForm(name, email, level, skills, null, company, yearsExperience, supportedTypes);
    }
}
