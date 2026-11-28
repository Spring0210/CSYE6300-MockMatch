package com.mockmatch.user;

import java.util.Set;

/** Raw sign-up data handed to an {@link AccountFactory}. */
public record NewAccount(String email, String displayName, String rawPassword, String timezone,
                         Set<Topic> wantsToPractice, Set<Topic> canCoach) {
}
