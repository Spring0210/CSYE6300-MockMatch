package com.mockmatch.factory;

import com.mockmatch.model.User;
import com.mockmatch.model.UserType;
import com.mockmatch.util.IdGenerator;

import java.util.regex.Pattern;

/**
 * <b>Factory Method pattern.</b>
 *
 * <p>{@link #register(RegistrationForm)} is the fixed registration algorithm that every user
 * goes through (validate common fields, assign an id). The one step that differs, actually
 * instantiating the right {@link User} subclass, is deferred to the subclass via the factory
 * method {@link #createUser(String, RegistrationForm)}. Client code (the CLI, the seeder, the
 * tests) never calls {@code new Candidate(...)} or {@code new Interviewer(...)} directly, so
 * adding a new user type later (e.g. an Admin in Milestone 2) only requires a new factory.</p>
 */
public abstract class UserFactory {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    protected final IdGenerator ids;

    protected UserFactory(IdGenerator ids) {
        this.ids = ids;
    }

    /** Returns the factory for the requested user type. */
    public static UserFactory forType(UserType type, IdGenerator ids) {
        return switch (type) {
            case CANDIDATE -> new CandidateFactory(ids);
            case INTERVIEWER -> new InterviewerFactory(ids);
        };
    }

    /** Template of the registration process; the varying step is {@link #createUser}. */
    public final User register(RegistrationForm form) {
        if (form.name() == null || form.name().isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (form.email() == null || !EMAIL.matcher(form.email()).matches()) {
            throw new IllegalArgumentException("A valid email is required");
        }
        if (form.level() == null) {
            throw new IllegalArgumentException("Level is required");
        }
        if (form.skills() == null || form.skills().isEmpty()) {
            throw new IllegalArgumentException("At least one skill is required");
        }
        validateSpecific(form);
        return createUser(ids.next(idPrefix()), form);
    }

    /** The factory method: each subclass decides which concrete User to build. */
    protected abstract User createUser(String id, RegistrationForm form);

    /** Hook for type-specific validation. */
    protected abstract void validateSpecific(RegistrationForm form);

    protected abstract String idPrefix();
}
