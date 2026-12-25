package com.knowledgejourney.catalog.service;

import com.knowledgejourney.catalog.dto.DomainDto;
import com.knowledgejourney.catalog.entity.Domain;
import com.knowledgejourney.catalog.repository.DomainRepository;
import com.knowledgejourney.catalog.repository.LearningResourceRepository;
import com.knowledgejourney.catalog.repository.TopicRepository;
import com.knowledgejourney.common.exception.ConflictException;
import com.knowledgejourney.common.exception.NotFoundException;
import com.knowledgejourney.common.util.SlugGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DomainService {

    private final DomainRepository domainRepository;
    private final TopicRepository topicRepository;
    private final LearningResourceRepository resourceRepository;

    @Transactional(readOnly = true)
    public Page<DomainDto.Response> list(String keyword, Boolean activeOnly, Pageable pageable) {
        boolean onlyActive = Boolean.TRUE.equals(activeOnly);
        String q = keyword == null ? "" : keyword.trim();

        Page<Domain> page;
        if (!q.isEmpty() && onlyActive) {
            page = domainRepository.findByActiveTrueAndNameContainingIgnoreCase(q, pageable);
        } else if (!q.isEmpty()) {
            page = domainRepository.findByNameContainingIgnoreCase(q, pageable);
        } else if (onlyActive) {
            page = domainRepository.findByActiveTrue(pageable);
        } else {
            page = domainRepository.findAll(pageable);
        }
        return page.map(DomainDto.Response::from);
    }

    @Transactional(readOnly = true)
    public DomainDto.Response getById(Long id) {
        return DomainDto.Response.from(requireEntity(id));
    }

    @Transactional(readOnly = true)
    public Domain requireEntity(Long id) {
        return domainRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Domain", id));
    }

    @Transactional
    public DomainDto.Response create(DomainDto.SaveRequest request) {
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);

        if (domainRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Domain name already exists: " + name);
        }
        if (domainRepository.existsBySlug(slug)) {
            throw new ConflictException("Domain slug already exists: " + slug);
        }

        Domain domain = new Domain();
        domain.setName(name);
        domain.setSlug(slug);
        domain.setDescription(blankToNull(request.description()));
        domain.setActive(request.active() == null || request.active());
        return DomainDto.Response.from(domainRepository.save(domain));
    }

    @Transactional
    public DomainDto.Response update(Long id, DomainDto.SaveRequest request) {
        Domain domain = requireEntity(id);
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);

        if (domainRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Domain name already exists: " + name);
        }
        if (domainRepository.existsBySlugAndIdNot(slug, id)) {
            throw new ConflictException("Domain slug already exists: " + slug);
        }

        domain.setName(name);
        domain.setSlug(slug);
        domain.setDescription(blankToNull(request.description()));
        if (request.active() != null) {
            domain.setActive(request.active());
        }
        return DomainDto.Response.from(domainRepository.save(domain));
    }

    @Transactional
    public void delete(Long id) {
        Domain domain = requireEntity(id);
        if (topicRepository.existsByDomainId(id)) {
            throw new ConflictException("Domain cannot be deleted while topics belong to it");
        }
        if (resourceRepository.existsByDomainId(id)) {
            throw new ConflictException("Domain cannot be deleted while learning resources belong to it");
        }
        domainRepository.delete(domain);
    }

    private String resolveSlug(String requested, String fallback) {
        return SlugGenerator.from((requested == null || requested.isBlank()) ? fallback : requested);
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
