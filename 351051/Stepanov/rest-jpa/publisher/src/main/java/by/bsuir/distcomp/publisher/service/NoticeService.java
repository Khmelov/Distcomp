package by.bsuir.distcomp.publisher.service;

import by.bsuir.distcomp.publisher.dto.NoticeRequestTo;
import by.bsuir.distcomp.publisher.dto.NoticeResponseTo;
import by.bsuir.distcomp.publisher.entity.Notice;
import by.bsuir.distcomp.publisher.exception.NotFoundException;
import by.bsuir.distcomp.publisher.mapper.NoticeMapper;
import by.bsuir.distcomp.publisher.repository.GenericRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import by.bsuir.distcomp.publisher.repository.Selection;
import java.util.List;

@Service
@Transactional
public class NoticeService {

    private final GenericRepository<Notice, Long> repository;
    private final StoryService storyService;
    private final NoticeMapper mapper;

    public NoticeService(GenericRepository<Notice, Long> repository, StoryService storyService,
                          NoticeMapper mapper) {
        this.repository = repository;
        this.storyService = storyService;
        this.mapper = mapper;
    }

    public NoticeResponseTo create(NoticeRequestTo request) {
        Notice entity = mapper.toEntity(request);
        entity.setId(null);
        entity.setStory(storyService.get(request.storyId()));
        return mapper.toResponse(repository.save(entity));
    }

    @Transactional(readOnly = true)
    public NoticeResponseTo findById(Long id) { return mapper.toResponse(get(id)); }

    @Transactional(readOnly = true)
    public List<NoticeResponseTo> findAll() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<NoticeResponseTo> select(Selection selection) {
        return repository.select("content", selection).stream().map(mapper::toResponse).toList();
    }

    public NoticeResponseTo update(NoticeRequestTo request) {
        Notice entity = get(request.id());
        mapper.update(entity, request);
        if (request.storyId() != null) {
            entity.setStory(storyService.get(request.storyId()));
        }
        return mapper.toResponse(repository.save(entity));
    }

    public NoticeResponseTo patch(Long id, NoticeRequestTo request) {
        Notice entity = get(id);
        if (request.content() != null) entity.setContent(request.content());
        if (request.storyId() != null) entity.setStory(storyService.get(request.storyId()));
        return mapper.toResponse(repository.save(entity));
    }

    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new NotFoundException("Notice", id);
        }
    }

    Notice get(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Notice", id));
    }
}
