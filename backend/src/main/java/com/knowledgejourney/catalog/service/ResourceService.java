package com.knowledgejourney.catalog.service;

import com.knowledgejourney.catalog.dto.ChapterDto;
import com.knowledgejourney.catalog.dto.GenreDto;
import com.knowledgejourney.catalog.dto.ResourceDto;
import com.knowledgejourney.catalog.dto.ResourceFileDto;
import com.knowledgejourney.catalog.dto.TopicDto;
import com.knowledgejourney.catalog.entity.Book;
import com.knowledgejourney.catalog.entity.Difficulty;
import com.knowledgejourney.catalog.entity.Domain;
import com.knowledgejourney.catalog.entity.Genre;
import com.knowledgejourney.catalog.entity.LearningResource;
import com.knowledgejourney.catalog.entity.PublishStatus;
import com.knowledgejourney.catalog.entity.ResourceFile;
import com.knowledgejourney.catalog.entity.ResourceKind;
import com.knowledgejourney.catalog.entity.Topic;
import com.knowledgejourney.catalog.repository.BookRepository;
import com.knowledgejourney.catalog.repository.ChapterRepository;
import com.knowledgejourney.catalog.repository.GenreRepository;
import com.knowledgejourney.catalog.repository.LearningResourceRepository;
import com.knowledgejourney.catalog.repository.ResourceFileRepository;
import com.knowledgejourney.catalog.repository.TopicRepository;
import com.knowledgejourney.catalog.storage.BinaryStorage;
import com.knowledgejourney.common.exception.BadRequestException;
import com.knowledgejourney.common.exception.ConflictException;
import com.knowledgejourney.common.exception.NotFoundException;
import com.knowledgejourney.common.util.SlugGenerator;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResourceService {

    private final LearningResourceRepository resourceRepository;
    private final BookRepository bookRepository;
    private final ChapterRepository chapterRepository;
    private final ResourceFileRepository fileRepository;
    private final DomainService domainService;
    private final TopicRepository topicRepository;
    private final GenreRepository genreRepository;
    private final BinaryStorage binaryStorage;

    @Transactional(readOnly = true)
    public Page<ResourceDto.Summary> search(
            String keyword,
            Long domainId,
            Long topicId,
            Long genreId,
            ResourceKind resourceKind,
            Difficulty difficulty,
            PublishStatus publishStatus,
            Pageable pageable
    ) {
        Specification<LearningResource> spec = (root, query, cb) -> {
            List<Predicate> filters = new ArrayList<>();

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                filters.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("author"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("summary"), "")), pattern)
                ));
            }
            if (domainId != null) {
                filters.add(cb.equal(root.get("domain").get("id"), domainId));
            }
            if (topicId != null) {
                if (query != null) query.distinct(true);
                Join<LearningResource, Topic> topicJoin = root.join("topics", JoinType.INNER);
                filters.add(cb.equal(topicJoin.get("id"), topicId));
            }
            if (genreId != null) {
                if (query != null) query.distinct(true);
                Join<LearningResource, Genre> genreJoin = root.join("genres", JoinType.INNER);
                filters.add(cb.equal(genreJoin.get("id"), genreId));
            }
            if (resourceKind != null) {
                filters.add(cb.equal(root.get("resourceKind"), resourceKind));
            }
            if (difficulty != null) {
                filters.add(cb.equal(root.get("difficulty"), difficulty));
            }
            if (publishStatus != null) {
                filters.add(cb.equal(root.get("publishStatus"), publishStatus));
            }

            return cb.and(filters.toArray(Predicate[]::new));
        };

        Page<LearningResource> page = resourceRepository.findAll(spec, pageable);
        List<Long> ids = page.getContent().stream().map(LearningResource::getId).toList();
        Map<Long, Book> booksByResourceId = ids.isEmpty()
                ? Map.of()
                : bookRepository.findByResourceIdIn(ids).stream()
                        .collect(Collectors.toMap(Book::getResourceId, Function.identity()));

        return page.map(r -> ResourceDto.Summary.from(r, booksByResourceId.get(r.getId())));
    }

    @Transactional(readOnly = true)
    public ResourceDto.Detail getDetail(Long id) {
        LearningResource resource = resourceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("LearningResource", id));

        Book book = bookRepository.findById(id).orElse(null);
        List<ChapterDto.Response> chapters = book == null
                ? List.of()
                : chapterRepository.findByBookResourceIdOrderByChapterNumberAsc(id).stream()
                        .map(ChapterDto.Response::from).toList();
        List<ResourceFileDto.Response> files = fileRepository.findByResourceIdOrderByUploadedAtDesc(id).stream()
                .map(ResourceFileDto.Response::from).toList();

        return new ResourceDto.Detail(
                resource.getId(),
                resource.getDomain().getId(),
                resource.getDomain().getName(),
                resource.getResourceKind(),
                resource.getTitle(),
                resource.getSlug(),
                resource.getSummary(),
                resource.getAuthor(),
                resource.getExternalUrl(),
                resource.getLanguageCode(),
                resource.getDifficulty(),
                resource.getEstimatedMinutes(),
                resource.getPublishStatus(),
                resource.getTopics().stream()
                        .sorted(Comparator.comparing(Topic::getName, String.CASE_INSENSITIVE_ORDER))
                        .map(TopicDto.Response::from).toList(),
                resource.getGenres().stream()
                        .sorted(Comparator.comparing(Genre::getName, String.CASE_INSENSITIVE_ORDER))
                        .map(GenreDto.Response::from).toList(),
                ResourceDto.BookOutput.from(book),
                chapters,
                files,
                resource.getCreatedAt(),
                resource.getUpdatedAt()
        );
    }

    @Transactional
    public ResourceDto.Detail create(ResourceDto.CreateRequest request) {
        Domain domain = domainService.requireEntity(request.domainId());
        String title = request.title().trim();
        String slug = SlugGenerator.from((request.slug() == null || request.slug().isBlank()) ? title : request.slug());

        if (resourceRepository.existsBySlug(slug)) {
            throw new ConflictException("Resource slug already exists: " + slug);
        }

        LearningResource resource = new LearningResource();
        resource.setDomain(domain);
        resource.setResourceKind(request.resourceKind());
        resource.setTitle(title);
        resource.setSlug(slug);
        resource.setSummary(blankToNull(request.summary()));
        resource.setAuthor(blankToNull(request.author()));
        resource.setExternalUrl(blankToNull(request.externalUrl()));
        resource.setLanguageCode((request.languageCode() == null || request.languageCode().isBlank()) ? "en" : request.languageCode().trim());
        resource.setDifficulty(request.difficulty() != null ? request.difficulty() : Difficulty.BEGINNER);
        resource.setEstimatedMinutes(request.estimatedMinutes());
        resource.setPublishStatus(request.publishStatus() != null ? request.publishStatus() : PublishStatus.PUBLISHED);
        resource.setTopics(resolveTopics(request.topicIds()));
        resource.setGenres(resolveGenres(request.genreIds()));

        LearningResource saved = resourceRepository.save(resource);
        syncBook(saved, request.book(), null);
        return getDetail(saved.getId());
    }

    @Transactional
    public ResourceDto.Detail update(Long id, ResourceDto.UpdateRequest request) {
        LearningResource resource = requireEntity(id);
        Domain domain = domainService.requireEntity(request.domainId());
        String title = request.title().trim();
        String slug = SlugGenerator.from((request.slug() == null || request.slug().isBlank()) ? title : request.slug());

        if (resourceRepository.existsBySlugAndIdNot(slug, id)) {
            throw new ConflictException("Resource slug already exists: " + slug);
        }

        resource.setDomain(domain);
        resource.setResourceKind(request.resourceKind());
        resource.setTitle(title);
        resource.setSlug(slug);
        resource.setSummary(blankToNull(request.summary()));
        resource.setAuthor(blankToNull(request.author()));
        resource.setExternalUrl(blankToNull(request.externalUrl()));
        resource.setLanguageCode((request.languageCode() == null || request.languageCode().isBlank()) ? "en" : request.languageCode().trim());
        resource.setDifficulty(request.difficulty());
        resource.setEstimatedMinutes(request.estimatedMinutes());
        resource.setPublishStatus(request.publishStatus());
        resource.setTopics(resolveTopics(request.topicIds()));
        resource.setGenres(resolveGenres(request.genreIds()));

        LearningResource saved = resourceRepository.save(resource);
        Book currentBook = bookRepository.findById(id).orElse(null);
        syncBook(saved, request.book(), currentBook);
        return getDetail(saved.getId());
    }

    @Transactional
    public void delete(Long id) {
        LearningResource resource = requireEntity(id);
        List<ResourceFile> attachedFiles = fileRepository.findByResourceIdOrderByUploadedAtDesc(id);
        List<String> storageKeys = attachedFiles.stream()
                .map(ResourceFile::getStorageKey)
                .toList();

        if (!attachedFiles.isEmpty()) {
            fileRepository.deleteAll(attachedFiles);
        }
        bookRepository.findById(id).ifPresent(book -> {
            chapterRepository.deleteByBookResourceId(id);
            bookRepository.delete(book);
        });
        resourceRepository.delete(resource);
        removeFilesAfterCommit(storageKeys);
    }

    @Transactional(readOnly = true)
    public void assertExists(Long id) {
        if (!resourceRepository.existsById(id)) {
            throw new NotFoundException("LearningResource", id);
        }
    }

    @Transactional(readOnly = true)
    public LearningResource requireEntity(Long id) {
        return resourceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("LearningResource", id));
    }

    private void syncBook(LearningResource resource, ResourceDto.BookInput input, Book existing) {
        if (resource.getResourceKind() == ResourceKind.BOOK) {
            if (input == null && existing == null) {
                Book emptyBook = new Book();
                emptyBook.setResource(resource);
                bookRepository.save(emptyBook);
                return;
            }
            if (input == null) {
                return;
            }
            String isbn = blankToNull(input.isbn());
            if (isbn != null) {
                boolean taken = existing == null
                        ? bookRepository.existsByIsbn(isbn)
                        : bookRepository.existsByIsbnAndResourceIdNot(isbn, resource.getId());
                if (taken) {
                    throw new ConflictException("Book ISBN already exists: " + isbn);
                }
            }
            Book target = existing != null ? existing : new Book();
            target.setResource(resource);
            target.setIsbn(isbn);
            target.setPublisher(blankToNull(input.publisher()));
            target.setPublishYear(input.publishYear());
            target.setPageCount(input.pageCount());
            target.setEdition(blankToNull(input.edition()));
            bookRepository.save(target);
        } else if (existing != null) {
            chapterRepository.deleteByBookResourceId(resource.getId());
            bookRepository.delete(existing);
        }
    }

    private void removeFilesAfterCommit(List<String> storageKeys) {
        if (storageKeys.isEmpty()) {
            return;
        }
        Runnable cleanup = () -> storageKeys.forEach(binaryStorage::remove);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cleanup.run();
                }
            });
        } else {
            cleanup.run();
        }
    }

    private Set<Topic> resolveTopics(Set<Long> topicIds) {
        if (topicIds == null || topicIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<Topic> topics = topicRepository.findAllById(topicIds);
        if (topics.size() != topicIds.size()) {
            throw new BadRequestException("One or more topic IDs do not exist");
        }
        return new LinkedHashSet<>(topics);
    }

    private Set<Genre> resolveGenres(Set<Long> genreIds) {
        if (genreIds == null || genreIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<Genre> genres = genreRepository.findAllById(genreIds);
        if (genres.size() != genreIds.size()) {
            throw new BadRequestException("One or more genre IDs do not exist");
        }
        return new LinkedHashSet<>(genres);
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
