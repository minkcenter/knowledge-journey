package com.knowledgejourney.catalog.repository;

import com.knowledgejourney.catalog.entity.Domain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DomainRepository extends JpaRepository<Domain, Long> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, Long id);
    Page<Domain> findByActiveTrue(Pageable pageable);
    Page<Domain> findByNameContainingIgnoreCase(String keyword, Pageable pageable);
    Page<Domain> findByActiveTrueAndNameContainingIgnoreCase(String keyword, Pageable pageable);
}
