package com.knowledgejourney.catalog.repository;

import com.knowledgejourney.catalog.entity.ResourceFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResourceFileRepository extends JpaRepository<ResourceFile, Long> {
    List<ResourceFile> findByResourceIdOrderByUploadedAtDesc(Long resourceId);
    Optional<ResourceFile> findByIdAndResourceId(Long fileId, Long resourceId);
}
