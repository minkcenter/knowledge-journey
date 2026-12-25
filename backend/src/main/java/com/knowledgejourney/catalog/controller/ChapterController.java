package com.knowledgejourney.catalog.controller;

import com.knowledgejourney.catalog.dto.ChapterDto;
import com.knowledgejourney.catalog.service.ChapterService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/resources/{resourceId}/chapters")
@RequiredArgsConstructor
public class ChapterController {

    private final ChapterService chapterService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ChapterDto.Response>>> listByBook(@PathVariable Long resourceId) {
        return ResponseEntity.ok(ApiResponse.success("Chapters fetched", chapterService.listByBook(resourceId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ChapterDto.Response>> create(
            @PathVariable Long resourceId,
            @Valid @RequestBody ChapterDto.SaveRequest request
    ) {
        ChapterDto.Response created = chapterService.create(resourceId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Chapter created", created));
    }

    @PutMapping("/{chapterId}")
    public ResponseEntity<ApiResponse<ChapterDto.Response>> update(
            @PathVariable Long resourceId,
            @PathVariable Long chapterId,
            @Valid @RequestBody ChapterDto.SaveRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success("Chapter updated", chapterService.update(resourceId, chapterId, request)));
    }

    @DeleteMapping("/{chapterId}")
    public ResponseEntity<Void> delete(@PathVariable Long resourceId, @PathVariable Long chapterId) {
        chapterService.delete(resourceId, chapterId);
        return ResponseEntity.noContent().build();
    }
}
