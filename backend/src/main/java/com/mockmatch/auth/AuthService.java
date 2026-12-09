package com.mockmatch.auth;

import com.mockmatch.auth.AuthDtos.AuthResponse;
import com.mockmatch.auth.AuthDtos.LoginRequest;
import com.mockmatch.auth.AuthDtos.RegisterRequest;
import com.mockmatch.common.ApiException;
import com.mockmatch.user.NewAccount;
import com.mockmatch.user.StudentAccountFactory;
import com.mockmatch.user.User;
import com.mockmatch.user.UserRepository;
import com.mockmatch.user.UserView;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final AuthTokenRepository tokens;
    private final StudentAccountFactory studentFactory;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final Duration tokenTtl;

    public AuthService(UserRepository users, AuthTokenRepository tokens, StudentAccountFactory studentFactory,
                       PasswordEncoder passwordEncoder, Clock clock,
                       @Value("${mockmatch.token-ttl-hours:72}") long ttlHours) {
        this.users = users;
        this.tokens = tokens;
        this.studentFactory = studentFactory;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.tokenTtl = Duration.ofHours(ttlHours);
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (users.existsByEmailIgnoreCase(req.email().trim())) {
            throw ApiException.conflict("An account with this email already exists");
        }
        User user = users.save(studentFactory.create(new NewAccount(req.email(), req.displayName(), req.password(),
                req.timezone(), req.wantsToPractice(), req.canCoach())));
        return issue(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmailIgnoreCase(req.email().trim())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized("Incorrect email or password"));
        return issue(user);
    }

    @Transactional
    public void logout(String token) {
        tokens.deleteById(token);
    }

    /** Returns the user id for a valid token, or throws 401. */
    @Transactional(readOnly = true)
    public User authenticate(String token) {
        AuthToken t = tokens.findById(token)
                .filter(x -> x.getExpiresAt().isAfter(Instant.now(clock)))
                .orElseThrow(() -> ApiException.unauthorized("Please log in again"));
        return t.getUser();
    }

    // Generates a random opaque token (not a JWT) and persists it so AuthInterceptor can look it up per request.
    private AuthResponse issue(User user) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new AuthToken(token, user, Instant.now(clock).plus(tokenTtl)));
        return new AuthResponse(token, UserView.of(user));
    }
}
