package com.knowledgejourney.catalog.controller;

import com.knowledgejourney.catalog.dto.ResourceFileDto;
import com.knowledgejourney.catalog.entity.AttachmentKind;
import com.knowledgejourney.catalog.entity.ResourceFile;
import com.knowledgejourney.catalog.service.ResourceFileService;
import com.knowledgejourney.catalog.service.ResourceFileService.DownloadPayload;
import com.knowledgejourney.common.api.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/resources/{resourceId}/files")
@RequiredArgsConstructor
public class ResourceFileController {

    private final ResourceFileService fileService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ResourceFileDto.Response>>> listByResource(@PathVariable Long resourceId) {
        return ResponseEntity.ok(ApiResponse.success("Resource files fetched", fileService.listByResource(resourceId)));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ResourceFileDto.Response>> upload(
            @PathVariable Long resourceId,
            @RequestParam("kind") AttachmentKind attachmentKind,
            @RequestParam("file") MultipartFile file
    ) {
        ResourceFileDto.Response uploaded = fileService.upload(resourceId, attachmentKind, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("File uploaded", uploaded));
    }

    @GetMapping("/{fileId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long resourceId, @PathVariable Long fileId) {
        DownloadPayload payload = fileService.openForDownload(resourceId, fileId);
        ResourceFile meta = payload.metadata();

        ContentDisposition disposition = (meta.getAttachmentKind() == AttachmentKind.COVER
                ? ContentDisposition.inline()
                : ContentDisposition.attachment())
                .filename(meta.getOriginalName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(meta.getMimeType()))
                .contentLength(meta.getSizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(payload.content());
    }

    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> delete(@PathVariable Long resourceId, @PathVariable Long fileId) {
        fileService.delete(resourceId, fileId);
        return ResponseEntity.noContent().build();
    }
}
