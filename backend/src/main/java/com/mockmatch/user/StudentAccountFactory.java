package com.mockmatch.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

/** Regular students: the only accounts that can be created through public sign-up. */
@Component
public class StudentAccountFactory extends AccountFactory {

    public StudentAccountFactory(PasswordEncoder encoder, Clock clock) {
        super(encoder, clock);
    }

    @Override
    protected User instantiate(String email, String displayName, String passwordHash, String timezone, Instant now) {
        return new User(email, displayName, passwordHash, Role.USER, timezone, now);
    }

    @Override
    protected void applyDefaults(User user, NewAccount req) {
        user.updateProfile(null, null, req.wantsToPractice(), req.canCoach());
    }
}
