package com.knowledgejourney.catalog.repository;

import com.knowledgejourney.catalog.entity.Topic;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    @EntityGraph(attributePaths = {"domain", "parent"})
    List<Topic> findByDomainIdOrderByNameAsc(Long domainId);

    @EntityGraph(attributePaths = {"domain", "parent"})
    List<Topic> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = {"domain", "parent"})
    Optional<Topic> findWithRelationsById(Long id);

    boolean existsByDomainId(Long domainId);
    boolean existsByParentId(Long parentId);
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, Long id);
}
