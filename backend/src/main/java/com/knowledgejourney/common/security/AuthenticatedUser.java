package com.knowledgejourney.common.security;

import java.util.Set;

/**
 * Lightweight immutable security principal stored in the SecurityContext
 * so other modules can read the caller's identity without depending on Identity entities.
 */
public record AuthenticatedUser(
        Long id,
        String email,
        Set<String> roles
) {
    public boolean hasRole(String roleName) {
        return roles.contains(roleName);
    }

    public boolean isAdmin() {
        return hasRole("ROLE_ADMIN");
    }
}
