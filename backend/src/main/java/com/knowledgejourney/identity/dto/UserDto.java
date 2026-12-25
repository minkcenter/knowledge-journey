package com.knowledgejourney.identity.dto;

import com.knowledgejourney.identity.entity.UserAccount;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class UserDto {

    private UserDto() {
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "Display name is required")
            @Size(max = 120, message = "Display name must not exceed 120 characters")
            String displayName
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required")
            String currentPassword,

            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 72, message = "New password must be between 8 and 72 characters")
            String newPassword
    ) {
    }

    public record ProfileResponse(
            Long id,
            String email,
            String displayName,
            boolean enabled,
            List<String> roles,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static ProfileResponse from(UserAccount user) {
            List<String> roleNames = user.getRoles().stream()
                    .map(role -> role.getName().name())
                    .sorted()
                    .toList();
            return new ProfileResponse(
                    user.getId(),
                    user.getEmail(),
                    user.getDisplayName(),
                    user.isEnabled(),
                    roleNames,
                    user.getCreatedAt(),
                    user.getUpdatedAt()
            );
        }
    }
}
