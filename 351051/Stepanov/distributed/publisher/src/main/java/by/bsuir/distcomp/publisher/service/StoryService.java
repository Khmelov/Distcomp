package by.bsuir.distcomp.publisher.service;

import by.bsuir.distcomp.publisher.dto.StoryRequestTo;
import by.bsuir.distcomp.publisher.dto.StoryResponseTo;
import by.bsuir.distcomp.publisher.entity.Story;
import by.bsuir.distcomp.publisher.exception.DuplicateException;
import by.bsuir.distcomp.publisher.exception.NotFoundException;
import by.bsuir.distcomp.publisher.mapper.StoryMapper;
import by.bsuir.distcomp.publisher.repository.GenericRepository;
import by.bsuir.distcomp.publisher.entity.Tag;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import by.bsuir.distcomp.publisher.repository.Selection;
import java.util.List;
import org.springframework.cache.annotation.*;
import java.util.Set;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class StoryService {

    private final GenericRepository<Story, Long> repository;
    private final WriterService writerService;
    private final StoryMapper mapper;
    private final GenericRepository<Tag, Long> tags;

    public StoryService(GenericRepository<Story, Long> repository, WriterService writerService,
                        StoryMapper mapper, GenericRepository<Tag, Long> tags) {
        this.repository = repository;
        this.writerService = writerService;
        this.mapper = mapper;
        this.tags = tags;
    }

    @CachePut(value = "stories", key = "#result.id")
    public StoryResponseTo create(StoryRequestTo request) {
        if (repository.findAll().stream().anyMatch(t -> t.getTitle().equals(request.title()))) {
            throw new DuplicateException("Story with title=%s already exists".formatted(request.title()));
        }
        Story entity = mapper.toEntity(request);
        entity.setId(null);
        entity.setWriter(writerService.get(request.writerId()));
        applyTags(entity, request.tags());
        return mapper.toResponse(repository.save(entity));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "stories", key = "#id")
    public StoryResponseTo findById(Long id) { return mapper.toResponse(get(id)); }

    @Transactional(readOnly = true)
    public List<StoryResponseTo> findAll() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<StoryResponseTo> select(Selection selection) {
        return repository.select("title", selection).stream().map(mapper::toResponse).toList();
    }

    @CachePut(value = "stories", key = "#result.id")
    public StoryResponseTo update(StoryRequestTo request) {
        Story entity = get(request.id());
        mapper.update(entity, request);
        if (request.writerId() != null) {
            entity.setWriter(writerService.get(request.writerId()));
        }
        applyTags(entity, request.tags());
        return mapper.toResponse(repository.save(entity));
    }

    @CachePut(value = "stories", key = "#id")
    public StoryResponseTo patch(Long id, StoryRequestTo request) {
        Story entity = get(id);
        if (request.title() != null) entity.setTitle(request.title());
        if (request.content() != null) entity.setContent(request.content());
        if (request.writerId() != null) entity.setWriter(writerService.get(request.writerId()));
        applyTags(entity, request.tags());
        return mapper.toResponse(repository.save(entity));
    }

    private void applyTags(Story story, Set<String> names) {
        if (names == null) return;
        Map<String, Tag> known = tags.findAll().stream()
                .collect(Collectors.toMap(Tag::getName, Function.identity()));
        story.getTags().clear();
        for (String name : names) {
            Tag tag = known.get(name);
            if (tag == null) {
                tag = new Tag();
                tag.setName(name);
                tag = tags.save(tag);
            }
            story.getTags().add(tag);
        }
    }

    @Caching(evict = {@CacheEvict(value = "stories", key = "#id"),
            @CacheEvict(value = "tags", allEntries = true)})
    public void delete(Long id) {
        Set<Tag> removed = Set.copyOf(get(id).getTags());
        if (!repository.deleteById(id)) {
            throw new NotFoundException("Story", id);
        }
        if (removed.isEmpty()) return;
        Set<Long> used = repository.findAll().stream()
                .flatMap(story -> story.getTags().stream())
                .map(Tag::getId).collect(Collectors.toSet());
        for (Tag tag : removed) {
            if (!used.contains(tag.getId())) tags.deleteById(tag.getId());
        }
    }

    Story get(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Story", id));
    }
}
