package com.knowledgejourney.catalog.service;

import com.knowledgejourney.catalog.dto.GenreDto;
import com.knowledgejourney.catalog.entity.Genre;
import com.knowledgejourney.catalog.repository.GenreRepository;
import com.knowledgejourney.catalog.repository.LearningResourceRepository;
import com.knowledgejourney.common.exception.ConflictException;
import com.knowledgejourney.common.exception.NotFoundException;
import com.knowledgejourney.common.util.SlugGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GenreService {

    private final GenreRepository genreRepository;
    private final LearningResourceRepository resourceRepository;

    @Transactional(readOnly = true)
    public List<GenreDto.Response> listAll() {
        return genreRepository.findAllByOrderByNameAsc().stream()
                .map(GenreDto.Response::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public GenreDto.Response getById(Long id) {
        return GenreDto.Response.from(requireEntity(id));
    }

    @Transactional
    public GenreDto.Response create(GenreDto.SaveRequest request) {
        String name = request.name().trim();
        String slug = SlugGenerator.from((request.slug() == null || request.slug().isBlank()) ? name : request.slug());

        if (genreRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Genre name already exists: " + name);
        }
        if (genreRepository.existsBySlug(slug)) {
            throw new ConflictException("Genre slug already exists: " + slug);
        }

        Genre genre = new Genre();
        genre.setName(name);
        genre.setSlug(slug);
        genre.setDescription(blankToNull(request.description()));
        return GenreDto.Response.from(genreRepository.save(genre));
    }

    @Transactional
    public GenreDto.Response update(Long id, GenreDto.SaveRequest request) {
        Genre genre = requireEntity(id);
        String name = request.name().trim();
        String slug = SlugGenerator.from((request.slug() == null || request.slug().isBlank()) ? name : request.slug());

        if (genreRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Genre name already exists: " + name);
        }
        if (genreRepository.existsBySlugAndIdNot(slug, id)) {
            throw new ConflictException("Genre slug already exists: " + slug);
        }

        genre.setName(name);
        genre.setSlug(slug);
        genre.setDescription(blankToNull(request.description()));
        return GenreDto.Response.from(genreRepository.save(genre));
    }

    @Transactional
    public void delete(Long id) {
        Genre genre = requireEntity(id);
        if (resourceRepository.isGenreInUse(id)) {
            throw new ConflictException("Genre cannot be deleted while it is attached to learning resources");
        }
        genreRepository.delete(genre);
    }

    private Genre requireEntity(Long id) {
        return genreRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Genre", id));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
