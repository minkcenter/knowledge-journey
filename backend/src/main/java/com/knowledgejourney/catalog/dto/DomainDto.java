package com.knowledgejourney.catalog.dto;

import com.knowledgejourney.catalog.entity.Domain;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class DomainDto {

    private DomainDto() {
    }

    public record SaveRequest(
            @NotBlank(message = "Domain name is required")
            @Size(max = 100, message = "Domain name must not exceed 100 characters")
            String name,

            @Size(max = 120, message = "Slug must not exceed 120 characters")
            String slug,

            @Size(max = 500, message = "Description must not exceed 500 characters")
            String description,

            Boolean active
    ) {
    }

    public record Response(
            Long id,
            String name,
            String slug,
            String description,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static Response from(Domain d) {
            return new Response(
                    d.getId(),
                    d.getName(),
                    d.getSlug(),
                    d.getDescription(),
                    d.isActive(),
                    d.getCreatedAt(),
                    d.getUpdatedAt()
            );
        }
    }
}
