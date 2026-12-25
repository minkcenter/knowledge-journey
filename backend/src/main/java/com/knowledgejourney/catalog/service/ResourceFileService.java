package com.knowledgejourney.catalog.service;

import com.knowledgejourney.catalog.dto.ResourceFileDto;
import com.knowledgejourney.catalog.entity.AttachmentKind;
import com.knowledgejourney.catalog.entity.LearningResource;
import com.knowledgejourney.catalog.entity.ResourceFile;
import com.knowledgejourney.catalog.repository.ResourceFileRepository;
import com.knowledgejourney.catalog.storage.BinaryStorage;
import com.knowledgejourney.catalog.storage.BinaryStorage.StoredObject;
import com.knowledgejourney.common.exception.BadRequestException;
import com.knowledgejourney.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ResourceFileService {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");

    private final ResourceFileRepository fileRepository;
    private final ResourceService resourceService;
    private final BinaryStorage binaryStorage;

    public record DownloadPayload(ResourceFile metadata, Resource content) {
    }

    @Transactional(readOnly = true)
    public List<ResourceFileDto.Response> listByResource(Long resourceId) {
        resourceService.assertExists(resourceId);
        return fileRepository.findByResourceIdOrderByUploadedAtDesc(resourceId).stream()
                .map(ResourceFileDto.Response::from)
                .toList();
    }

    @Transactional
    public ResourceFileDto.Response upload(Long resourceId, AttachmentKind attachmentKind, MultipartFile file) {
        LearningResource resource = resourceService.requireEntity(resourceId);
        validateAttachmentCompatibility(attachmentKind, file);
        StoredObject stored = binaryStorage.save(file, "resource-" + resourceId);

        ResourceFile entity = new ResourceFile();
        entity.setResource(resource);
        entity.setOriginalName(stored.safeOriginalName());
        entity.setStorageKey(stored.storageKey());
        entity.setMimeType(stored.detectedMimeType());
        entity.setSizeBytes(stored.sizeBytes());
        entity.setAttachmentKind(attachmentKind);
        return ResourceFileDto.Response.from(fileRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public DownloadPayload openForDownload(Long resourceId, Long fileId) {
        ResourceFile entity = fileRepository.findByIdAndResourceId(fileId, resourceId)
                .orElseThrow(() -> new NotFoundException("ResourceFile", fileId));
        Resource stream = binaryStorage.open(entity.getStorageKey());
        return new DownloadPayload(entity, stream);
    }

    @Transactional
    public void delete(Long resourceId, Long fileId) {
        ResourceFile entity = fileRepository.findByIdAndResourceId(fileId, resourceId)
                .orElseThrow(() -> new NotFoundException("ResourceFile", fileId));
        String key = entity.getStorageKey();
        fileRepository.delete(entity);
        removeAfterCommit(key);
    }

    private void validateAttachmentCompatibility(AttachmentKind kind, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return;
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.contains(".")) {
            return;
        }
        String ext = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        switch (kind) {
            case COVER -> {
                if (!IMAGE_EXTENSIONS.contains(ext)) {
                    throw new BadRequestException("Cover attachment must be an image (png, jpg, jpeg, webp)");
                }
            }
            case PDF -> {
                if (!"pdf".equals(ext)) {
                    throw new BadRequestException("PDF attachment must have a .pdf extension");
                }
            }
            case EPUB -> {
                if (!"epub".equals(ext)) {
                    throw new BadRequestException("EPUB attachment must have a .epub extension");
                }
            }
            case ATTACHMENT -> {
                // Any supported storage extension is allowed
            }
        }
    }

    private void removeAfterCommit(String storageKey) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    binaryStorage.remove(storageKey);
                }
            });
        } else {
            binaryStorage.remove(storageKey);
        }
    }
}
