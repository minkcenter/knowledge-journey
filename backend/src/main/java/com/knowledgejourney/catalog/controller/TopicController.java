package com.knowledgejourney.catalog.controller;

import com.knowledgejourney.catalog.dto.TopicDto;
import com.knowledgejourney.catalog.service.TopicService;
import com.knowledgejourney.common.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

import java.util.List;

@RestController
@RequestMapping("/api/topics")
@RequiredArgsConstructor
public class TopicController {

    private final TopicService topicService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<TopicDto.Response>>> list(
            @RequestParam(required = false) Long domainId
    ) {
        return ResponseEntity.ok(ApiResponse.success("Topics fetched", topicService.list(domainId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TopicDto.Response>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Topic fetched", topicService.getById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TopicDto.Response>> create(@Valid @RequestBody TopicDto.SaveRequest request) {
        TopicDto.Response created = topicService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Topic created", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TopicDto.Response>> update(
            @PathVariable Long id,
            @Valid @RequestBody TopicDto.SaveRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success("Topic updated", topicService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        topicService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
