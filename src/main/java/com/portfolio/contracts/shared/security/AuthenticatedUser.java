package com.portfolio.contracts.shared.security;

import java.util.UUID;

public class AuthenticatedUser {
    private final UUID id;
    private final String username;
    private final Role role;

    public AuthenticatedUser(UUID id, String username, Role role) {
        this.id = id;
        this.username = username;
        this.role = role;
    }

    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public Role getRole() { return role; }
}
