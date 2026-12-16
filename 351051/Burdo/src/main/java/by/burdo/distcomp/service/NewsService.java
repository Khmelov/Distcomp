package by.burdo.distcomp.service;

import by.burdo.distcomp.dto.request.NewsRequestTo;
import by.burdo.distcomp.dto.request.NewsSearchFilter;
import by.burdo.distcomp.dto.response.EditorResponseTo;
import by.burdo.distcomp.dto.response.NewsResponseTo;
import by.burdo.distcomp.dto.response.PostResponseTo;
import by.burdo.distcomp.dto.response.StickerResponseTo;
import by.burdo.distcomp.exception.DuplicateValueException;
import by.burdo.distcomp.exception.EntityNotFoundException;
import by.burdo.distcomp.exception.ReferenceNotFoundException;
import by.burdo.distcomp.mapper.EditorMapper;
import by.burdo.distcomp.mapper.NewsMapper;
import by.burdo.distcomp.model.BaseEntity;
import by.burdo.distcomp.model.News;
import by.burdo.distcomp.repository.EditorRepository;
import by.burdo.distcomp.repository.NewsRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
@Validated
public class NewsService {

    static final String ENTITY_NAME = "News";

    private final NewsRepository newsRepository;
    private final EditorRepository editorRepository;
    private final StickerService stickerService;
    private final PostService postService;
    private final NewsMapper newsMapper;
    private final EditorMapper editorMapper;

    public NewsService(NewsRepository newsRepository, EditorRepository editorRepository,
                       StickerService stickerService, PostService postService,
                       NewsMapper newsMapper, EditorMapper editorMapper) {
        this.newsRepository = newsRepository;
        this.editorRepository = editorRepository;
        this.stickerService = stickerService;
        this.postService = postService;
        this.newsMapper = newsMapper;
        this.editorMapper = editorMapper;
    }

    public List<NewsResponseTo> findAll(NewsSearchFilter filter) {
        if (filter == null || filter.isEmpty()) {
            return newsMapper.toResponseList(newsRepository.findAll());
        }
        return newsMapper.toResponseList(search(filter));
    }

    public NewsResponseTo findById(Long id) {
        return newsMapper.toResponse(getExisting(id));
    }

    public NewsResponseTo create(@NotNull @Valid NewsRequestTo request) {
        ensureEditorExists(request.editorId());
        ensureTitleIsUnique(request.title(), null);
        News news = newsMapper.toEntity(request);
        LocalDateTime now = currentTime();
        news.setCreated(now);
        news.setModified(now);
        news.replaceStickerIds(stickerService.resolveIdsByNames(request.stickers()));
        return newsMapper.toResponse(newsRepository.save(news));
    }

    public NewsResponseTo update(@NotNull Long id, @NotNull @Valid NewsRequestTo request) {
        News news = getExisting(id);
        ensureEditorExists(request.editorId());
        ensureTitleIsUnique(request.title(), id);
        newsMapper.updateEntity(news, request);
        news.setModified(currentTime());
        if (request.stickers() != null) {
            news.replaceStickerIds(stickerService.resolveIdsByNames(request.stickers()));
        }
        return newsMapper.toResponse(newsRepository.save(news));
    }

    public void delete(Long id) {
        getExisting(id);
        deleteWithPosts(id);
    }

    public void deleteByEditorId(Long editorId) {
        newsRepository.findByEditorId(editorId)
                .forEach(news -> deleteWithPosts(news.getId()));
    }

    public EditorResponseTo findEditorByNewsId(Long newsId) {
        Long editorId = getExisting(newsId).getEditorId();
        return editorRepository.findById(editorId)
                .map(editorMapper::toResponse)
                .orElseThrow(() -> new EntityNotFoundException(EditorService.ENTITY_NAME, editorId));
    }

    public List<StickerResponseTo> findStickersByNewsId(Long newsId) {
        return stickerService.findAllByIds(getExisting(newsId).getStickerIds());
    }

    public List<PostResponseTo> findPostsByNewsId(Long newsId) {
        getExisting(newsId);
        return postService.findByNewsId(newsId);
    }

    private List<News> search(NewsSearchFilter filter) {
        Set<Long> requiredStickerIds = new HashSet<>();
        if (filter.stickerIds() != null) {
            requiredStickerIds.addAll(filter.stickerIds());
        }
        if (filter.stickerNames() != null) {
            Set<Long> idsByNames = stickerService.findIdsByNames(filter.stickerNames());
            if (idsByNames.size() < Set.copyOf(filter.stickerNames()).size()) {
                return List.of();
            }
            requiredStickerIds.addAll(idsByNames);
        }
        Optional<Long> editorId = Optional.ofNullable(filter.editorLogin())
                .flatMap(editorRepository::findByLogin)
                .map(BaseEntity::getId);
        if (filter.editorLogin() != null && editorId.isEmpty()) {
            return List.of();
        }
        return newsRepository.findAll().stream()
                .filter(news -> news.getStickerIds().containsAll(requiredStickerIds))
                .filter(news -> editorId.map(news.getEditorId()::equals).orElse(true))
                .filter(news -> containsIgnoreCase(news.getTitle(), filter.title()))
                .filter(news -> containsIgnoreCase(news.getContent(), filter.content()))
                .toList();
    }

    private void deleteWithPosts(Long newsId) {
        postService.deleteByNewsId(newsId);
        newsRepository.deleteById(newsId);
    }

    private News getExisting(Long id) {
        return newsRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ENTITY_NAME, id));
    }

    private void ensureEditorExists(Long editorId) {
        if (!editorRepository.existsById(editorId)) {
            throw new ReferenceNotFoundException(EditorService.ENTITY_NAME, editorId);
        }
    }

    private void ensureTitleIsUnique(String title, Long currentId) {
        newsRepository.findByTitle(title)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateValueException(ENTITY_NAME, "title", title);
                });
    }

    private static boolean containsIgnoreCase(String value, String fragment) {
        return fragment == null || value.toLowerCase(Locale.ROOT).contains(fragment.toLowerCase(Locale.ROOT));
    }

    private static LocalDateTime currentTime() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
