package com.knowledgejourney.catalog.dto;

import com.knowledgejourney.catalog.entity.Genre;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class GenreDto {

    private GenreDto() {
    }

    public record SaveRequest(
            @NotBlank(message = "Genre name is required")
            @Size(max = 80, message = "Genre name must not exceed 80 characters")
            String name,

            @Size(max = 100, message = "Slug must not exceed 100 characters")
            String slug,

            @Size(max = 300, message = "Description must not exceed 300 characters")
            String description
    ) {
    }

    public record Response(
            Long id,
            String name,
            String slug,
            String description,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static Response from(Genre g) {
            return new Response(g.getId(), g.getName(), g.getSlug(), g.getDescription(), g.getCreatedAt(), g.getUpdatedAt());
        }
    }
}
