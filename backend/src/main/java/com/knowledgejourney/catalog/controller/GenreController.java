package com.knowledgejourney.catalog.controller;

import com.knowledgejourney.catalog.dto.GenreDto;
import com.knowledgejourney.catalog.service.GenreService;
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
@RequestMapping("/api/genres")
@RequiredArgsConstructor
public class GenreController {

    private final GenreService genreService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<GenreDto.Response>>> listAll() {
        return ResponseEntity.ok(ApiResponse.success("Genres fetched", genreService.listAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<GenreDto.Response>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Genre fetched", genreService.getById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<GenreDto.Response>> create(@Valid @RequestBody GenreDto.SaveRequest request) {
        GenreDto.Response created = genreService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Genre created", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<GenreDto.Response>> update(
            @PathVariable Long id,
            @Valid @RequestBody GenreDto.SaveRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success("Genre updated", genreService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        genreService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
