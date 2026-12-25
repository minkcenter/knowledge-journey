package com.knowledgejourney.catalog.controller;

import com.knowledgejourney.catalog.dto.DomainDto;
import com.knowledgejourney.catalog.service.DomainService;
import com.knowledgejourney.common.api.ApiResponse;
import com.knowledgejourney.common.api.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
@RequestMapping("/api/domains")
@RequiredArgsConstructor
public class DomainController {

    private final DomainService domainService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<DomainDto.Response>>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean activeOnly,
            @PageableDefault(size = 20, sort = "name") Pageable pageable
    ) {
        Page<DomainDto.Response> result = domainService.list(keyword, activeOnly, pageable);
        return ResponseEntity.ok(ApiResponse.success("Domains fetched", PageResponse.of(result)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DomainDto.Response>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Domain fetched", domainService.getById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<DomainDto.Response>> create(@Valid @RequestBody DomainDto.SaveRequest request) {
        DomainDto.Response created = domainService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Domain created", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<DomainDto.Response>> update(
            @PathVariable Long id,
            @Valid @RequestBody DomainDto.SaveRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success("Domain updated", domainService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        domainService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
