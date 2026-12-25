package com.knowledgejourney.catalog.repository;

import com.knowledgejourney.catalog.entity.LearningResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LearningResourceRepository extends JpaRepository<LearningResource, Long>,
        JpaSpecificationExecutor<LearningResource> {

    @Override
    @EntityGraph(attributePaths = {"domain"})
    Page<LearningResource> findAll(Specification<LearningResource> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"domain", "topics", "genres"})
    Optional<LearningResource> findWithDetailsById(Long id);

    boolean existsByDomainId(Long domainId);
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, Long id);

    @Query("select count(r) > 0 from LearningResource r join r.topics t where t.id = :topicId")
    boolean isTopicInUse(@Param("topicId") Long topicId);

    @Query("select count(r) > 0 from LearningResource r join r.genres g where g.id = :genreId")
    boolean isGenreInUse(@Param("genreId") Long genreId);
}
