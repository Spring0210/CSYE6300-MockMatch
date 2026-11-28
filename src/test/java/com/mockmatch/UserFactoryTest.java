package com.mockmatch;

import com.mockmatch.factory.RegistrationForm;
import com.mockmatch.factory.UserFactory;
import com.mockmatch.model.Candidate;
import com.mockmatch.model.InterviewType;
import com.mockmatch.model.Interviewer;
import com.mockmatch.model.Level;
import com.mockmatch.model.User;
import com.mockmatch.model.UserType;
import com.mockmatch.util.IdGenerator;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserFactoryTest {
    private final IdGenerator ids = new IdGenerator();

    @Test
    void candidateFactoryCreatesCandidate() {
        User u = UserFactory.forType(UserType.CANDIDATE, ids).register(
                RegistrationForm.candidate("Alex", "alex@x.com", Level.JUNIOR, Set.of("Java"), "SDE"));
        assertInstanceOf(Candidate.class, u);
        assertEquals("C-001", u.getId());
        assertEquals("SDE", ((Candidate) u).getTargetRole());
    }

    @Test
    void interviewerFactoryCreatesInterviewerAndDefaultsToAllTypes() {
        User u = UserFactory.forType(UserType.INTERVIEWER, ids).register(
                RegistrationForm.interviewer("Pat", "pat@x.com", Level.SENIOR, Set.of("Go"), "", 5, Set.of()));
        Interviewer i = assertInstanceOf(Interviewer.class, u);
        assertEquals("I-001", i.getId());
        assertEquals("Independent", i.getCompany());
        assertTrue(i.supports(InterviewType.BEHAVIORAL));
    }

    @Test
    void skillsAreNormalised() {
        User u = UserFactory.forType(UserType.CANDIDATE, ids).register(
                RegistrationForm.candidate("Alex", "alex@x.com", Level.JUNIOR, Set.of(" Java ", "SQL"), "SDE"));
        assertEquals(Set.of("java", "sql"), u.getSkills());
    }

    @Test
    void commonValidationRejectsBadEmail() {
        UserFactory f = UserFactory.forType(UserType.CANDIDATE, ids);
        assertThrows(IllegalArgumentException.class, () -> f.register(
                RegistrationForm.candidate("Alex", "not-an-email", Level.JUNIOR, Set.of("Java"), "SDE")));
    }

    @Test
    void typeSpecificValidationRuns() {
        assertThrows(IllegalArgumentException.class, () -> UserFactory.forType(UserType.CANDIDATE, ids).register(
                RegistrationForm.candidate("Alex", "alex@x.com", Level.JUNIOR, Set.of("Java"), " ")));
        assertThrows(IllegalArgumentException.class, () -> UserFactory.forType(UserType.INTERVIEWER, ids).register(
                RegistrationForm.interviewer("Pat", "pat@x.com", Level.SENIOR, Set.of("Go"), "Acme", 0, Set.of())));
    }

    @Test
    void duplicateEmailRejectedByPlatform() {
        TestFixtures fx = new TestFixtures();
        assertThrows(IllegalArgumentException.class, () -> fx.platform.mediator().register(UserType.CANDIDATE,
                RegistrationForm.candidate("Other Alex", "ALEX@example.com", Level.MID, Set.of("Java"), "SDE")));
    }
}
