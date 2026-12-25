package com.knowledgejourney.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AuthDto {

    private AuthDto() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Email format is invalid")
            @Size(max = 180, message = "Email must not exceed 180 characters")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
            String password,

            @NotBlank(message = "Display name is required")
            @Size(max = 120, message = "Display name must not exceed 120 characters")
            String displayName
    ) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Email format is invalid")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {
    }

    public record RefreshRequest(
            @NotBlank(message = "Refresh token is required")
            String refreshToken
    ) {
    }

    public record LogoutRequest(
            String refreshToken
    ) {
    }

    public record UserSummary(
            Long id,
            String email,
            String displayName,
            List<String> roles
    ) {
    }

    public record TokenResponse(
            String tokenType,
            String accessToken,
            long expiresInSeconds,
            String refreshToken,
            long refreshExpiresInSeconds,
            UserSummary user
    ) {
    }
}
