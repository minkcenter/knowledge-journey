package com.knowledgejourney.catalog.dto;

import com.knowledgejourney.catalog.entity.Chapter;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class ChapterDto {

    private ChapterDto() {
    }

    public record SaveRequest(
            @NotNull(message = "Chapter number is required")
            @Min(value = 1, message = "Chapter number must be at least 1")
            Integer chapterNumber,

            @NotBlank(message = "Chapter title is required")
            @Size(max = 255, message = "Chapter title must not exceed 255 characters")
            String title,

            @Size(max = 4000, message = "Overview must not exceed 4000 characters")
            String overview,

            @Min(value = 1, message = "Start page must be at least 1")
            Integer startPage,

            @Min(value = 1, message = "End page must be at least 1")
            Integer endPage
    ) {
    }

    public record Response(
            Long id,
            Long bookId,
            Integer chapterNumber,
            String title,
            String overview,
            Integer startPage,
            Integer endPage,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static Response from(Chapter c) {
            return new Response(
                    c.getId(),
                    c.getBook().getResourceId(),
                    c.getChapterNumber(),
                    c.getTitle(),
                    c.getOverview(),
                    c.getStartPage(),
                    c.getEndPage(),
                    c.getCreatedAt(),
                    c.getUpdatedAt()
            );
        }
    }
}
