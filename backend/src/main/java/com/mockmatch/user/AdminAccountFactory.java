package com.mockmatch.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

/** Administrators: no practice profile, never appear in recommendations. Created by the seeder only. */
@Component
public class AdminAccountFactory extends AccountFactory {

    public AdminAccountFactory(PasswordEncoder encoder, Clock clock) {
        super(encoder, clock);
    }

    @Override
    protected User instantiate(String email, String displayName, String passwordHash, String timezone, Instant now) {
        return new User(email, displayName, passwordHash, Role.ADMIN, timezone, now);
    }
}
