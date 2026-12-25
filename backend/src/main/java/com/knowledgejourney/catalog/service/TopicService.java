package com.knowledgejourney.catalog.service;

import com.knowledgejourney.catalog.dto.TopicDto;
import com.knowledgejourney.catalog.entity.Domain;
import com.knowledgejourney.catalog.entity.Topic;
import com.knowledgejourney.catalog.repository.LearningResourceRepository;
import com.knowledgejourney.catalog.repository.TopicRepository;
import com.knowledgejourney.common.exception.BadRequestException;
import com.knowledgejourney.common.exception.ConflictException;
import com.knowledgejourney.common.exception.NotFoundException;
import com.knowledgejourney.common.util.SlugGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TopicService {

    private final TopicRepository topicRepository;
    private final DomainService domainService;
    private final LearningResourceRepository resourceRepository;

    @Transactional(readOnly = true)
    public List<TopicDto.Response> list(Long domainId) {
        List<Topic> rows = domainId != null
                ? topicRepository.findByDomainIdOrderByNameAsc(domainId)
                : topicRepository.findAllByOrderByNameAsc();
        return rows.stream().map(TopicDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public TopicDto.Response getById(Long id) {
        Topic topic = topicRepository.findWithRelationsById(id)
                .orElseThrow(() -> new NotFoundException("Topic", id));
        return TopicDto.Response.from(topic);
    }

    @Transactional
    public TopicDto.Response create(TopicDto.SaveRequest request) {
        Domain domain = domainService.requireEntity(request.domainId());
        Topic parent = resolveParent(request.parentId(), domain.getId(), null);

        String name = request.name().trim();
        String slug = SlugGenerator.from((request.slug() == null || request.slug().isBlank()) ? name : request.slug());
        if (topicRepository.existsBySlug(slug)) {
            throw new ConflictException("Topic slug already exists: " + slug);
        }

        Topic topic = new Topic();
        topic.setDomain(domain);
        topic.setParent(parent);
        topic.setName(name);
        topic.setSlug(slug);
        topic.setDescription(blankToNull(request.description()));
        return TopicDto.Response.from(topicRepository.save(topic));
    }

    @Transactional
    public TopicDto.Response update(Long id, TopicDto.SaveRequest request) {
        Topic topic = topicRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Topic", id));
        Domain domain = domainService.requireEntity(request.domainId());
        Topic parent = resolveParent(request.parentId(), domain.getId(), id);

        String name = request.name().trim();
        String slug = SlugGenerator.from((request.slug() == null || request.slug().isBlank()) ? name : request.slug());
        if (topicRepository.existsBySlugAndIdNot(slug, id)) {
            throw new ConflictException("Topic slug already exists: " + slug);
        }

        topic.setDomain(domain);
        topic.setParent(parent);
        topic.setName(name);
        topic.setSlug(slug);
        topic.setDescription(blankToNull(request.description()));
        return TopicDto.Response.from(topicRepository.save(topic));
    }

    @Transactional
    public void delete(Long id) {
        Topic topic = topicRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Topic", id));
        if (topicRepository.existsByParentId(id)) {
            throw new ConflictException("Topic cannot be deleted while it has child topics");
        }
        if (resourceRepository.isTopicInUse(id)) {
            throw new ConflictException("Topic cannot be deleted while it is attached to learning resources");
        }
        topicRepository.delete(topic);
    }

    private Topic resolveParent(Long parentId, Long domainId, Long selfId) {
        if (parentId == null) {
            return null;
        }
        if (parentId.equals(selfId)) {
            throw new BadRequestException("A topic cannot be its own parent");
        }
        Topic parent = topicRepository.findById(parentId)
                .orElseThrow(() -> new NotFoundException("Parent topic", parentId));
        if (!parent.getDomain().getId().equals(domainId)) {
            throw new BadRequestException("Parent topic must belong to the same domain");
        }
        if (selfId != null) {
            Topic cursor = parent;
            while (cursor != null) {
                if (selfId.equals(cursor.getId())) {
                    throw new BadRequestException("Topic hierarchy cannot contain a cycle");
                }
                cursor = cursor.getParent();
            }
        }
        return parent;
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
