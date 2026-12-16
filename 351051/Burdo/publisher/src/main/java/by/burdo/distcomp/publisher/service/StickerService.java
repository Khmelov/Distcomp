package by.burdo.distcomp.publisher.service;

import by.burdo.distcomp.publisher.dto.request.StickerRequestTo;
import by.burdo.distcomp.publisher.dto.response.StickerResponseTo;
import by.burdo.distcomp.publisher.exception.DuplicateValueException;
import by.burdo.distcomp.publisher.exception.EntityNotFoundException;
import by.burdo.distcomp.publisher.mapper.StickerMapper;
import by.burdo.distcomp.publisher.model.Sticker;
import by.burdo.distcomp.publisher.repository.NewsRepository;
import by.burdo.distcomp.publisher.repository.StickerRepository;
import by.burdo.distcomp.publisher.cache.CacheEvictor;
import by.burdo.distcomp.publisher.cache.CacheNames;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Validated
@Transactional
public class StickerService {

    static final String ENTITY_NAME = "Sticker";

    private final StickerRepository stickerRepository;
    private final NewsRepository newsRepository;
    private final StickerMapper stickerMapper;
    private final CacheEvictor cacheEvictor;

    public StickerService(StickerRepository stickerRepository, NewsRepository newsRepository,
                          StickerMapper stickerMapper, CacheEvictor cacheEvictor) {
        this.stickerRepository = stickerRepository;
        this.newsRepository = newsRepository;
        this.stickerMapper = stickerMapper;
        this.cacheEvictor = cacheEvictor;
    }

    @Transactional(readOnly = true)
    public List<StickerResponseTo> findAll(Pageable pageable) {
        return stickerMapper.toResponseList(stickerRepository.findAll(pageable).getContent());
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.STICKERS, key = "#id")
    public StickerResponseTo findById(Long id) {
        return stickerMapper.toResponse(getExisting(id));
    }

    @CachePut(cacheNames = CacheNames.STICKERS, key = "#result.id()")
    public StickerResponseTo create(@NotNull @Valid StickerRequestTo request) {
        ensureNameIsUnique(request.name(), null);
        Sticker sticker = stickerMapper.toEntity(request);
        return stickerMapper.toResponse(stickerRepository.save(sticker));
    }

    @CachePut(cacheNames = CacheNames.STICKERS, key = "#id")
    public StickerResponseTo update(@NotNull Long id, @NotNull @Valid StickerRequestTo request) {
        Sticker sticker = getExisting(id);
        ensureNameIsUnique(request.name(), id);
        stickerMapper.updateEntity(sticker, request);
        return stickerMapper.toResponse(stickerRepository.save(sticker));
    }

    @CacheEvict(cacheNames = CacheNames.STICKERS, key = "#id", beforeInvocation = true)
    public void delete(Long id) {
        stickerRepository.delete(getExisting(id));
    }

    Set<Sticker> resolveByNames(Collection<String> names) {
        if (names == null) {
            return new HashSet<>();
        }
        return names.stream()
                .distinct()
                .map(name -> stickerRepository.findByName(name).orElseGet(() -> createByName(name)))
                .collect(Collectors.toCollection(HashSet::new));
    }

    void deleteUnused(Collection<Sticker> stickers) {
        stickers.stream()
                .filter(sticker -> !newsRepository.existsByStickersId(sticker.getId()))
                .forEach(sticker -> {
                    stickerRepository.delete(sticker);
                    cacheEvictor.evict(CacheNames.STICKERS, sticker.getId());
                });
    }

    private Sticker createByName(String name) {
        Sticker sticker = new Sticker();
        sticker.setName(name);
        return stickerRepository.save(sticker);
    }

    private Sticker getExisting(Long id) {
        return stickerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ENTITY_NAME, id));
    }

    private void ensureNameIsUnique(String name, Long currentId) {
        stickerRepository.findByName(name)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateValueException(ENTITY_NAME, "name", name);
                });
    }
}
