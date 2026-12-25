package com.knowledgejourney.catalog.service;

import com.knowledgejourney.catalog.dto.ChapterDto;
import com.knowledgejourney.catalog.entity.Book;
import com.knowledgejourney.catalog.entity.Chapter;
import com.knowledgejourney.catalog.repository.BookRepository;
import com.knowledgejourney.catalog.repository.ChapterRepository;
import com.knowledgejourney.common.exception.BadRequestException;
import com.knowledgejourney.common.exception.ConflictException;
import com.knowledgejourney.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChapterService {

    private final BookRepository bookRepository;
    private final ChapterRepository chapterRepository;

    @Transactional(readOnly = true)
    public List<ChapterDto.Response> listByBook(Long resourceId) {
        requireBook(resourceId);
        return chapterRepository.findByBookResourceIdOrderByChapterNumberAsc(resourceId).stream()
                .map(ChapterDto.Response::from)
                .toList();
    }

    @Transactional
    public ChapterDto.Response create(Long resourceId, ChapterDto.SaveRequest request) {
        Book book = requireBook(resourceId);
        validatePages(request.startPage(), request.endPage());
        if (chapterRepository.existsByBookResourceIdAndChapterNumber(resourceId, request.chapterNumber())) {
            throw new ConflictException("Chapter number " + request.chapterNumber() + " already exists for this book");
        }

        Chapter chapter = new Chapter();
        chapter.setBook(book);
        chapter.setChapterNumber(request.chapterNumber());
        chapter.setTitle(request.title().trim());
        chapter.setOverview(blankToNull(request.overview()));
        chapter.setStartPage(request.startPage());
        chapter.setEndPage(request.endPage());
        return ChapterDto.Response.from(chapterRepository.save(chapter));
    }

    @Transactional
    public ChapterDto.Response update(Long resourceId, Long chapterId, ChapterDto.SaveRequest request) {
        Chapter chapter = chapterRepository.findByIdAndBookResourceId(chapterId, resourceId)
                .orElseThrow(() -> new NotFoundException("Chapter", chapterId));
        validatePages(request.startPage(), request.endPage());
        if (chapterRepository.existsByBookResourceIdAndChapterNumberAndIdNot(resourceId, request.chapterNumber(), chapterId)) {
            throw new ConflictException("Chapter number " + request.chapterNumber() + " already exists for this book");
        }

        chapter.setChapterNumber(request.chapterNumber());
        chapter.setTitle(request.title().trim());
        chapter.setOverview(blankToNull(request.overview()));
        chapter.setStartPage(request.startPage());
        chapter.setEndPage(request.endPage());
        return ChapterDto.Response.from(chapterRepository.save(chapter));
    }

    @Transactional
    public void delete(Long resourceId, Long chapterId) {
        Chapter chapter = chapterRepository.findByIdAndBookResourceId(chapterId, resourceId)
                .orElseThrow(() -> new NotFoundException("Chapter", chapterId));
        chapterRepository.delete(chapter);
    }

    private Book requireBook(Long resourceId) {
        return bookRepository.findById(resourceId)
                .orElseThrow(() -> new NotFoundException("Book metadata was not found for resource id " + resourceId));
    }

    private void validatePages(Integer startPage, Integer endPage) {
        if (startPage != null && endPage != null && endPage < startPage) {
            throw new BadRequestException("End page must be greater than or equal to start page");
        }
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
