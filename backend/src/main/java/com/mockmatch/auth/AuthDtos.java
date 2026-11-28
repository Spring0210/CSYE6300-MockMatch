package com.mockmatch.auth;

import com.mockmatch.user.Topic;
import com.mockmatch.user.UserView;
import jakarta.validation.constraints.NotBlank;

import java.util.Set;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record RegisterRequest(@NotBlank String email, @NotBlank String displayName, @NotBlank String password,
                                  String timezone, Set<Topic> wantsToPractice, Set<Topic> canCoach) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record AuthResponse(String token, UserView user) {
    }
}
