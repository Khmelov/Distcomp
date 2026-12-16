package by.bsuir.distcomp.publisher.service;

import by.bsuir.distcomp.publisher.dto.TagRequestTo;
import by.bsuir.distcomp.publisher.dto.TagResponseTo;
import by.bsuir.distcomp.publisher.entity.Tag;
import by.bsuir.distcomp.publisher.exception.DuplicateException;
import by.bsuir.distcomp.publisher.exception.NotFoundException;
import by.bsuir.distcomp.publisher.mapper.TagMapper;
import by.bsuir.distcomp.publisher.repository.GenericRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import by.bsuir.distcomp.publisher.repository.Selection;
import java.util.List;
import org.springframework.cache.annotation.*;

@Service
@Transactional
public class TagService {

    private final GenericRepository<Tag, Long> repository;
    private final TagMapper mapper;

    public TagService(GenericRepository<Tag, Long> repository, TagMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @CachePut(value = "tags", key = "#result.id")
    public TagResponseTo create(TagRequestTo request) {
        if (repository.findAll().stream().anyMatch(t -> t.getName().equals(request.name()))) {
            throw new DuplicateException("Tag with name=%s already exists".formatted(request.name()));
        }
        Tag entity = mapper.toEntity(request);
        entity.setId(null);
        return mapper.toResponse(repository.save(entity));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "tags", key = "#id")
    public TagResponseTo findById(Long id) { return mapper.toResponse(get(id)); }

    @Transactional(readOnly = true)
    public List<TagResponseTo> findAll() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TagResponseTo> select(Selection selection) {
        return repository.select("name", selection).stream().map(mapper::toResponse).toList();
    }

    @CachePut(value = "tags", key = "#result.id")
    public TagResponseTo update(TagRequestTo request) {
        Tag entity = get(request.id());
        mapper.update(entity, request);
        return mapper.toResponse(repository.save(entity));
    }

    @CachePut(value = "tags", key = "#id")
    public TagResponseTo patch(Long id, TagRequestTo request) {
        Tag entity = get(id);
        if (request.name() != null) entity.setName(request.name());
        return mapper.toResponse(repository.save(entity));
    }

    @CacheEvict(value = "tags", key = "#id")
    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new NotFoundException("Tag", id);
        }
    }

    Tag get(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Tag", id));
    }
}
