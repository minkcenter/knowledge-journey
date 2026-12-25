package com.knowledgejourney.catalog.repository;

import com.knowledgejourney.catalog.entity.Chapter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChapterRepository extends JpaRepository<Chapter, Long> {
    List<Chapter> findByBookResourceIdOrderByChapterNumberAsc(Long bookId);
    Optional<Chapter> findByIdAndBookResourceId(Long chapterId, Long bookId);
    boolean existsByBookResourceIdAndChapterNumber(Long bookId, Integer chapterNumber);
    boolean existsByBookResourceIdAndChapterNumberAndIdNot(Long bookId, Integer chapterNumber, Long chapterId);
    void deleteByBookResourceId(Long bookId);
}
