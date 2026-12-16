package by.burdo.distcomp.service;

import by.burdo.distcomp.dto.request.StickerRequestTo;
import by.burdo.distcomp.dto.response.StickerResponseTo;
import by.burdo.distcomp.exception.DuplicateValueException;
import by.burdo.distcomp.exception.EntityNotFoundException;
import by.burdo.distcomp.mapper.StickerMapper;
import by.burdo.distcomp.model.BaseEntity;
import by.burdo.distcomp.model.Sticker;
import by.burdo.distcomp.repository.NewsRepository;
import by.burdo.distcomp.repository.StickerRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Validated
public class StickerService {

    static final String ENTITY_NAME = "Sticker";

    private final StickerRepository stickerRepository;
    private final NewsRepository newsRepository;
    private final StickerMapper stickerMapper;

    public StickerService(StickerRepository stickerRepository, NewsRepository newsRepository,
                          StickerMapper stickerMapper) {
        this.stickerRepository = stickerRepository;
        this.newsRepository = newsRepository;
        this.stickerMapper = stickerMapper;
    }

    public List<StickerResponseTo> findAll() {
        return stickerMapper.toResponseList(stickerRepository.findAll());
    }

    public StickerResponseTo findById(Long id) {
        return stickerMapper.toResponse(getExisting(id));
    }

    public StickerResponseTo create(@NotNull @Valid StickerRequestTo request) {
        ensureNameIsUnique(request.name(), null);
        Sticker sticker = stickerMapper.toEntity(request);
        return stickerMapper.toResponse(stickerRepository.save(sticker));
    }

    public StickerResponseTo update(@NotNull Long id, @NotNull @Valid StickerRequestTo request) {
        Sticker sticker = getExisting(id);
        ensureNameIsUnique(request.name(), id);
        stickerMapper.updateEntity(sticker, request);
        return stickerMapper.toResponse(stickerRepository.save(sticker));
    }

    public void delete(Long id) {
        getExisting(id);
        newsRepository.findByStickerId(id)
                .forEach(news -> news.removeStickerId(id));
        stickerRepository.deleteById(id);
    }

    public List<StickerResponseTo> findAllByIds(Collection<Long> ids) {
        return stickerMapper.toResponseList(stickerRepository.findAllById(ids));
    }

    public Set<Long> findIdsByNames(Collection<String> names) {
        return names.stream()
                .map(stickerRepository::findByName)
                .flatMap(Optional::stream)
                .map(BaseEntity::getId)
                .collect(Collectors.toSet());
    }

    public Set<Long> resolveIdsByNames(Collection<String> names) {
        if (names == null) {
            return Set.of();
        }
        return names.stream()
                .distinct()
                .map(name -> stickerRepository.findByName(name).orElseGet(() -> createByName(name)))
                .map(BaseEntity::getId)
                .collect(Collectors.toSet());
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
