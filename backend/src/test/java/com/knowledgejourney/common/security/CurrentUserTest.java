package com.knowledgejourney.common.security;

import com.knowledgejourney.common.exception.ForbiddenException;
import com.knowledgejourney.common.exception.UnauthorizedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void requiresAuthenticatedUser() {
        assertThatThrownBy(CurrentUser::require)
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void enforcesOwnerOrAdminChecks() {
        authenticate(new AuthenticatedUser(10L, "alice@example.com", Set.of("ROLE_USER")));
        assertThatCode(() -> CurrentUser.assertOwnerOrAdmin(10L)).doesNotThrowAnyException();
        assertThatThrownBy(() -> CurrentUser.assertOwnerOrAdmin(99L))
                .isInstanceOf(ForbiddenException.class);

        authenticate(new AuthenticatedUser(1L, "admin@example.com", Set.of("ROLE_ADMIN")));
        assertThatCode(() -> CurrentUser.assertOwnerOrAdmin(99L)).doesNotThrowAnyException();
    }

    private void authenticate(AuthenticatedUser user) {
        var auth = new UsernamePasswordAuthenticationToken(user, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
