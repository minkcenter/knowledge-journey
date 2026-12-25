package com.knowledgejourney.catalog.dto;

import com.knowledgejourney.catalog.entity.AttachmentKind;
import com.knowledgejourney.catalog.entity.ResourceFile;

import java.time.Instant;

public final class ResourceFileDto {

    private ResourceFileDto() {
    }

    public record Response(
            Long id,
            Long resourceId,
            String originalName,
            String mimeType,
            long sizeBytes,
            AttachmentKind attachmentKind,
            Instant uploadedAt
    ) {
        public static Response from(ResourceFile file) {
            return new Response(
                    file.getId(),
                    file.getResource().getId(),
                    file.getOriginalName(),
                    file.getMimeType(),
                    file.getSizeBytes(),
                    file.getAttachmentKind(),
                    file.getUploadedAt()
            );
        }
    }
}
