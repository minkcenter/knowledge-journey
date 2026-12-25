package com.knowledgejourney.common.security;

import com.knowledgejourney.common.exception.ForbiddenException;
import com.knowledgejourney.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static Optional<AuthenticatedUser> getOptional() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }
        if (auth.getPrincipal() instanceof AuthenticatedUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    public static AuthenticatedUser require() {
        return getOptional().orElseThrow(() -> new UnauthorizedException("Authentication is required"));
    }

    public static void assertOwnerOrAdmin(Long ownerUserId) {
        AuthenticatedUser caller = require();
        if (!caller.isAdmin() && !caller.id().equals(ownerUserId)) {
            throw new ForbiddenException("You do not have permission to access this resource");
        }
    }
}
