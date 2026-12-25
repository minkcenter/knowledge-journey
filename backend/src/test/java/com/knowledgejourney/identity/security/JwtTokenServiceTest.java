package com.knowledgejourney.identity.security;

import com.knowledgejourney.common.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenServiceTest {

    private static final String SECRET = "unit-test-signing-key-at-least-32-bytes-long-abc123";

    @Test
    void issuesAndParsesValidAccessToken() {
        JwtTokenService service = new JwtTokenService(new JwtProperties(SECRET, "kj-unit", 300, 3600));

        String token = service.issueAccessToken(42L, "learner@example.com", List.of("ROLE_USER"));
        Optional<AuthenticatedUser> parsed = service.parseAccessToken(token);

        assertThat(parsed).isPresent();
        assertThat(parsed.get().id()).isEqualTo(42L);
        assertThat(parsed.get().email()).isEqualTo("learner@example.com");
        assertThat(parsed.get().roles()).containsExactly("ROLE_USER");
    }

    @Test
    void rejectsTamperedWrongIssuerAndMalformedTokens() {
        JwtTokenService issuerA = new JwtTokenService(new JwtProperties(SECRET, "issuer-a", 300, 3600));
        JwtTokenService issuerB = new JwtTokenService(new JwtProperties(SECRET, "issuer-b", 300, 3600));
        JwtTokenService otherKey = new JwtTokenService(new JwtProperties(
                "different-signing-key-at-least-32-bytes-long-xyz789", "issuer-a", 300, 3600));

        String token = issuerA.issueAccessToken(1L, "user@example.com", List.of("ROLE_USER"));

        assertThat(issuerB.parseAccessToken(token)).isEmpty();
        assertThat(otherKey.parseAccessToken(token)).isEmpty();
        assertThat(issuerA.parseAccessToken(token + "tampered")).isEmpty();
        assertThat(issuerA.parseAccessToken("not.a.jwt")).isEmpty();
    }

    @Test
    void rejectsShortJwtSecret() {
        assertThatThrownBy(() -> new JwtProperties("too-short", "kj-unit", 300, 3600))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 bytes");
    }
}
