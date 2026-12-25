package com.knowledgejourney.catalog.controller;

import com.knowledgejourney.catalog.dto.ResourceDto;
import com.knowledgejourney.catalog.entity.Difficulty;
import com.knowledgejourney.catalog.entity.PublishStatus;
import com.knowledgejourney.catalog.entity.ResourceKind;
import com.knowledgejourney.catalog.service.ResourceService;
import com.knowledgejourney.common.api.ApiResponse;
import com.knowledgejourney.common.api.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class ResourceController {

    private final ResourceService resourceService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ResourceDto.Summary>>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long domainId,
            @RequestParam(required = false) Long topicId,
            @RequestParam(required = false) Long genreId,
            @RequestParam(required = false) ResourceKind resourceKind,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) PublishStatus publishStatus,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Page<ResourceDto.Summary> result = resourceService.search(
                keyword, domainId, topicId, genreId, resourceKind, difficulty, publishStatus, pageable
        );
        return ResponseEntity.ok(ApiResponse.success("Resources fetched", PageResponse.of(result)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ResourceDto.Detail>> getDetail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Resource fetched", resourceService.getDetail(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ResourceDto.Detail>> create(
            @Valid @RequestBody ResourceDto.CreateRequest request
    ) {
        ResourceDto.Detail created = resourceService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Resource created", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ResourceDto.Detail>> update(
            @PathVariable Long id,
            @Valid @RequestBody ResourceDto.UpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success("Resource updated", resourceService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        resourceService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
