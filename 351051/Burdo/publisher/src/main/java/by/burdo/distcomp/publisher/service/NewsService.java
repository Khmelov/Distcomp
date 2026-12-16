package by.burdo.distcomp.publisher.service;

import by.burdo.distcomp.publisher.dto.request.NewsRequestTo;
import by.burdo.distcomp.publisher.dto.request.NewsSearchFilter;
import by.burdo.distcomp.publisher.dto.response.EditorResponseTo;
import by.burdo.distcomp.publisher.dto.response.NewsResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.dto.response.StickerResponseTo;
import by.burdo.distcomp.publisher.exception.DuplicateValueException;
import by.burdo.distcomp.publisher.exception.EntityNotFoundException;
import by.burdo.distcomp.publisher.exception.ReferenceNotFoundException;
import by.burdo.distcomp.publisher.mapper.EditorMapper;
import by.burdo.distcomp.publisher.mapper.NewsMapper;
import by.burdo.distcomp.publisher.mapper.StickerMapper;
import by.burdo.distcomp.publisher.model.BaseEntity;
import by.burdo.distcomp.publisher.model.Editor;
import by.burdo.distcomp.publisher.model.News;
import by.burdo.distcomp.publisher.model.Sticker;
import by.burdo.distcomp.publisher.repository.EditorRepository;
import by.burdo.distcomp.publisher.repository.NewsRepository;
import by.burdo.distcomp.publisher.repository.specification.NewsSpecifications;
import by.burdo.distcomp.publisher.cache.CacheEvictor;
import by.burdo.distcomp.publisher.cache.CacheNames;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Validated
@Transactional
public class NewsService {

    static final String ENTITY_NAME = "News";

    private final NewsRepository newsRepository;
    private final EditorRepository editorRepository;
    private final StickerService stickerService;
    private final PostService postService;
    private final NewsMapper newsMapper;
    private final EditorMapper editorMapper;
    private final StickerMapper stickerMapper;
    private final CacheEvictor cacheEvictor;

    public NewsService(NewsRepository newsRepository, EditorRepository editorRepository,
                       StickerService stickerService, PostService postService,
                       NewsMapper newsMapper, EditorMapper editorMapper, StickerMapper stickerMapper,
                       CacheEvictor cacheEvictor) {
        this.newsRepository = newsRepository;
        this.editorRepository = editorRepository;
        this.stickerService = stickerService;
        this.postService = postService;
        this.newsMapper = newsMapper;
        this.editorMapper = editorMapper;
        this.stickerMapper = stickerMapper;
        this.cacheEvictor = cacheEvictor;
    }

    @Transactional(readOnly = true)
    public List<NewsResponseTo> findAll(NewsSearchFilter filter, Pageable pageable) {
        List<News> news = filter == null || filter.isEmpty()
                ? newsRepository.findAll(pageable).getContent()
                : newsRepository.findAll(NewsSpecifications.matching(filter), pageable).getContent();
        return newsMapper.toResponseList(news);
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.NEWS, key = "#id")
    public NewsResponseTo findById(Long id) {
        return newsMapper.toResponse(getExisting(id));
    }

    @CachePut(cacheNames = CacheNames.NEWS, key = "#result.id()")
    public NewsResponseTo create(@NotNull @Valid NewsRequestTo request) {
        Editor editor = getReferencedEditor(request.editorId());
        ensureTitleIsUnique(request.title(), null);
        News news = newsMapper.toEntity(request);
        LocalDateTime now = currentTime();
        news.setEditor(editor);
        news.setCreated(now);
        news.setModified(now);
        news.setStickers(stickerService.resolveByNames(request.stickers()));
        return newsMapper.toResponse(newsRepository.save(news));
    }

    @CachePut(cacheNames = CacheNames.NEWS, key = "#id")
    public NewsResponseTo update(@NotNull Long id, @NotNull @Valid NewsRequestTo request) {
        News news = getExisting(id);
        Editor editor = getReferencedEditor(request.editorId());
        ensureTitleIsUnique(request.title(), id);
        newsMapper.updateEntity(news, request);
        news.setEditor(editor);
        news.setModified(currentTime());
        if (request.stickers() != null) {
            Set<Sticker> previousStickers = new HashSet<>(news.getStickers());
            news.setStickers(stickerService.resolveByNames(request.stickers()));
            newsRepository.flush();
            stickerService.deleteUnused(previousStickers);
        }
        return newsMapper.toResponse(newsRepository.save(news));
    }

    public void delete(Long id) {
        cacheEvictor.evict(CacheNames.NEWS, id);
        deleteWithUnusedStickers(getExisting(id));
    }

    public void deleteByEditorId(Long editorId) {
        newsRepository.findByEditorId(editorId).forEach(this::deleteWithUnusedStickers);
    }

    @Transactional(readOnly = true)
    public EditorResponseTo findEditorByNewsId(Long newsId) {
        return editorMapper.toResponse(getExisting(newsId).getEditor());
    }

    @Transactional(readOnly = true)
    public List<StickerResponseTo> findStickersByNewsId(Long newsId) {
        List<Sticker> stickers = getExisting(newsId).getStickers().stream()
                .sorted(Comparator.comparing(BaseEntity::getId))
                .toList();
        return stickerMapper.toResponseList(stickers);
    }

    public List<PostResponseTo> findPostsByNewsId(Long newsId) {
        getExisting(newsId);
        return postService.findByNewsId(newsId);
    }

    private void deleteWithUnusedStickers(News news) {
        Set<Sticker> stickers = new HashSet<>(news.getStickers());
        postService.deleteByNewsId(news.getId());
        newsRepository.delete(news);
        newsRepository.flush();
        cacheEvictor.evict(CacheNames.NEWS, news.getId());
        stickerService.deleteUnused(stickers);
    }

    private News getExisting(Long id) {
        return newsRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ENTITY_NAME, id));
    }

    private Editor getReferencedEditor(Long editorId) {
        return editorRepository.findById(editorId)
                .orElseThrow(() -> new ReferenceNotFoundException(EditorService.ENTITY_NAME, editorId));
    }

    private void ensureTitleIsUnique(String title, Long currentId) {
        newsRepository.findByTitle(title)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateValueException(ENTITY_NAME, "title", title);
                });
    }

    private static LocalDateTime currentTime() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
