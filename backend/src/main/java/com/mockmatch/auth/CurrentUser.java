package com.mockmatch.auth;

import com.mockmatch.user.Role;

/** The authenticated caller, attached to each request by {@link AuthInterceptor}. */
public record CurrentUser(Long id, Role role) {
    public static final String ATTRIBUTE = "mockmatch.currentUser";

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
