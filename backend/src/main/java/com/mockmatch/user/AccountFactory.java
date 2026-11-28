package com.mockmatch.user;

import com.mockmatch.common.ApiException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.regex.Pattern;

/**
 * <b>Factory Method pattern.</b>
 *
 * <p>{@link #create(NewAccount)} is the fixed account-creation algorithm (normalise and validate
 * the common fields, hash the password). The step that differs per account type, building the
 * actual {@link User} with the right role and defaults, is the factory method
 * {@link #instantiate}. Controllers and the demo seeder never call the User constructor directly.</p>
 */
public abstract class AccountFactory {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    protected AccountFactory(PasswordEncoder passwordEncoder, Clock clock) {
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    public final User create(NewAccount req) {
        String email = req.email() == null ? "" : req.email().trim().toLowerCase();
        if (!EMAIL.matcher(email).matches()) {
            throw ApiException.badRequest("Please enter a valid email address");
        }
        if (req.displayName() == null || req.displayName().isBlank()) {
            throw ApiException.badRequest("Display name is required");
        }
        if (req.rawPassword() == null || req.rawPassword().length() < 8) {
            throw ApiException.badRequest("Password must be at least 8 characters");
        }
        String zone = req.timezone() == null || req.timezone().isBlank() ? "UTC" : req.timezone().trim();
        try {
            ZoneId.of(zone);
        } catch (Exception e) {
            throw ApiException.badRequest("Unknown time zone: " + zone);
        }
        User user = instantiate(email, req.displayName().trim(), passwordEncoder.encode(req.rawPassword()),
                zone, Instant.now(clock));
        applyDefaults(user, req);
        return user;
    }

    /** The factory method: each subclass builds its own kind of account. */
    protected abstract User instantiate(String email, String displayName, String passwordHash,
                                        String timezone, Instant now);

    /** Hook for role-specific defaults. */
    protected void applyDefaults(User user, NewAccount req) {
    }
}
