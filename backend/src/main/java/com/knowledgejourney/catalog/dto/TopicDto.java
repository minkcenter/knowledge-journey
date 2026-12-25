package com.knowledgejourney.catalog.dto;

import com.knowledgejourney.catalog.entity.Topic;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class TopicDto {

    private TopicDto() {
    }

    public record SaveRequest(
            @NotNull(message = "Domain id is required")
            Long domainId,

            Long parentId,

            @NotBlank(message = "Topic name is required")
            @Size(max = 120, message = "Topic name must not exceed 120 characters")
            String name,

            @Size(max = 150, message = "Slug must not exceed 150 characters")
            String slug,

            @Size(max = 500, message = "Description must not exceed 500 characters")
            String description
    ) {
    }

    public record Response(
            Long id,
            Long domainId,
            String domainName,
            Long parentId,
            String parentName,
            String name,
            String slug,
            String description,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static Response from(Topic t) {
            return new Response(
                    t.getId(),
                    t.getDomain().getId(),
                    t.getDomain().getName(),
                    t.getParent() != null ? t.getParent().getId() : null,
                    t.getParent() != null ? t.getParent().getName() : null,
                    t.getName(),
                    t.getSlug(),
                    t.getDescription(),
                    t.getCreatedAt(),
                    t.getUpdatedAt()
            );
        }
    }
}
