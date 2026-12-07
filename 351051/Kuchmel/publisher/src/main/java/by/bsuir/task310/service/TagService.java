package by.bsuir.task310.service;

import by.bsuir.task310.cache.CacheAside;
import by.bsuir.task310.cache.CacheRegion;
import by.bsuir.task310.dto.TagRequestTo;
import by.bsuir.task310.dto.TagResponseTo;
import by.bsuir.task310.entity.Tag;
import by.bsuir.task310.exception.ApiException;
import by.bsuir.task310.mapper.TagMapper;
import by.bsuir.task310.repository.IssueTagRepository;
import by.bsuir.task310.repository.TagRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TagService {
    private final TagRepository tags;
    private final IssueTagRepository issueTags;
    private final TagMapper mapper;
    private final RequestValidation validation;
    private final CacheAside cache;

    public TagService(TagRepository tags, IssueTagRepository issueTags,
                      TagMapper mapper, RequestValidation validation, CacheAside cache) {
        this.tags = tags;
        this.issueTags = issueTags;
        this.mapper = mapper;
        this.validation = validation;
        this.cache = cache;
    }

    @Transactional
    public TagResponseTo create(TagRequestTo request) {
        validation.validate(request);
        requireUnique(request.name(), null);
        Tag entity = new Tag();
        mapper.update(request, entity);
        Tag saved = tags.saveAndFlush(entity);
        cache.invalidateAfterCommit(CacheRegion.TAG, saved.getId());
        return mapper.toResponse(saved);
    }

    public List<TagResponseTo> findAll() {
        return tags.findAll(Sort.by("id")).stream().map(mapper::toResponse).toList();
    }

    public TagResponseTo findById(long id) {
        return mapper.toResponse(requireEntity(id));
    }

    @Transactional
    public TagResponseTo update(TagRequestTo request) {
        validation.validate(request);
        validation.requireId(request.id());
        long id = request.id();
        Tag entity = requireEntity(id);
        requireUnique(request.name(), id);
        mapper.update(request, entity);
        tags.flush();
        cache.invalidateAfterCommit(CacheRegion.TAG, id);
        return mapper.toResponse(entity);
    }

    @Transactional
    public void delete(long id) {
        Tag entity = requireEntity(id);
        if (issueTags.existsByTag_Id(id)) {
            throw new ApiException(40913, "Tag is linked to an issue");
        }
        tags.delete(entity);
        tags.flush();
        cache.invalidateAfterCommit(CacheRegion.TAG, id);
    }

    private Tag requireEntity(long id) {
        return tags.findById(id).orElseThrow(() -> new ApiException(40403, "Tag not found"));
    }

    private void requireUnique(String name, Long currentId) {
        boolean exists = currentId == null
                ? tags.existsByName(name)
                : tags.existsByNameAndIdNot(name, currentId);
        if (exists) {
            throw new ApiException(40903, "Tag name already exists");
        }
    }
}
