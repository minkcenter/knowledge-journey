package com.knowledgejourney.catalog.dto;

import com.knowledgejourney.catalog.entity.Book;
import com.knowledgejourney.catalog.entity.Difficulty;
import com.knowledgejourney.catalog.entity.LearningResource;
import com.knowledgejourney.catalog.entity.PublishStatus;
import com.knowledgejourney.catalog.entity.ResourceKind;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class ResourceDto {

    private ResourceDto() {
    }

    public record BookInput(
            @Size(max = 32, message = "ISBN must not exceed 32 characters")
            String isbn,

            @Size(max = 150, message = "Publisher must not exceed 150 characters")
            String publisher,

            @Min(value = 1400, message = "Publish year must be at least 1400")
            @Max(value = 2100, message = "Publish year must not exceed 2100")
            Integer publishYear,

            @Min(value = 1, message = "Page count must be at least 1")
            Integer pageCount,

            @Size(max = 50, message = "Edition must not exceed 50 characters")
            String edition
    ) {
    }

    public record BookOutput(
            String isbn,
            String publisher,
            Integer publishYear,
            Integer pageCount,
            String edition
    ) {
        public static BookOutput from(Book book) {
            if (book == null) return null;
            return new BookOutput(
                    book.getIsbn(),
                    book.getPublisher(),
                    book.getPublishYear(),
                    book.getPageCount(),
                    book.getEdition()
            );
        }
    }

    public record CreateRequest(
            @NotNull(message = "Domain id is required")
            Long domainId,

            @NotNull(message = "Resource kind is required")
            ResourceKind resourceKind,

            @NotBlank(message = "Title is required")
            @Size(max = 255, message = "Title must not exceed 255 characters")
            String title,

            @Size(max = 280, message = "Slug must not exceed 280 characters")
            String slug,

            @Size(max = 5000, message = "Summary must not exceed 5000 characters")
            String summary,

            @Size(max = 200, message = "Author must not exceed 200 characters")
            String author,

            @Size(max = 500, message = "External URL must not exceed 500 characters")
            String externalUrl,

            @Size(max = 16, message = "Language code must not exceed 16 characters")
            String languageCode,

            Difficulty difficulty,

            @Min(value = 1, message = "Estimated minutes must be at least 1")
            Integer estimatedMinutes,

            PublishStatus publishStatus,

            Set<Long> topicIds,
            Set<Long> genreIds,

            @Valid
            BookInput book
    ) {
    }

    public record UpdateRequest(
            @NotNull(message = "Domain id is required")
            Long domainId,

            @NotNull(message = "Resource kind is required")
            ResourceKind resourceKind,

            @NotBlank(message = "Title is required")
            @Size(max = 255, message = "Title must not exceed 255 characters")
            String title,

            @Size(max = 280, message = "Slug must not exceed 280 characters")
            String slug,

            @Size(max = 5000, message = "Summary must not exceed 5000 characters")
            String summary,

            @Size(max = 200, message = "Author must not exceed 200 characters")
            String author,

            @Size(max = 500, message = "External URL must not exceed 500 characters")
            String externalUrl,

            @Size(max = 16, message = "Language code must not exceed 16 characters")
            String languageCode,

            @NotNull(message = "Difficulty is required")
            Difficulty difficulty,

            @Min(value = 1, message = "Estimated minutes must be at least 1")
            Integer estimatedMinutes,

            @NotNull(message = "Publish status is required")
            PublishStatus publishStatus,

            Set<Long> topicIds,
            Set<Long> genreIds,

            @Valid
            BookInput book
    ) {
    }

    public record Summary(
            Long id,
            Long domainId,
            String domainName,
            ResourceKind resourceKind,
            String title,
            String slug,
            String author,
            String languageCode,
            Difficulty difficulty,
            Integer estimatedMinutes,
            PublishStatus publishStatus,
            Integer pageCount,
            Instant createdAt
    ) {
        public static Summary from(LearningResource r, Book book) {
            return new Summary(
                    r.getId(),
                    r.getDomain().getId(),
                    r.getDomain().getName(),
                    r.getResourceKind(),
                    r.getTitle(),
                    r.getSlug(),
                    r.getAuthor(),
                    r.getLanguageCode(),
                    r.getDifficulty(),
                    r.getEstimatedMinutes(),
                    r.getPublishStatus(),
                    book != null ? book.getPageCount() : null,
                    r.getCreatedAt()
            );
        }
    }

    public record Detail(
            Long id,
            Long domainId,
            String domainName,
            ResourceKind resourceKind,
            String title,
            String slug,
            String summary,
            String author,
            String externalUrl,
            String languageCode,
            Difficulty difficulty,
            Integer estimatedMinutes,
            PublishStatus publishStatus,
            List<TopicDto.Response> topics,
            List<GenreDto.Response> genres,
            BookOutput book,
            List<ChapterDto.Response> chapters,
            List<ResourceFileDto.Response> files,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}
