package by.bsuir.distcomp.discussion.service;

import by.bsuir.distcomp.discussion.dto.NoticeRequestTo;
import by.bsuir.distcomp.discussion.dto.NoticeResponseTo;
import by.bsuir.distcomp.discussion.entity.Notice;
import by.bsuir.distcomp.discussion.exception.NotFoundException;
import by.bsuir.distcomp.discussion.mapper.NoticeMapper;
import by.bsuir.distcomp.discussion.repository.NoticeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NoticeService {

    private final NoticeRepository repository;
    private final NoticeMapper mapper;

    public NoticeService(NoticeRepository repository, NoticeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public NoticeResponseTo create(NoticeRequestTo request) {
        Notice entity = mapper.toEntity(request);
        return mapper.toResponse(repository.save(entity));
    }

    public NoticeResponseTo findById(Long id) {
        return mapper.toResponse(get(id));
    }

    public List<NoticeResponseTo> findAll() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    public List<NoticeResponseTo> findByStoryId(Long storyId) {
        return repository.findByStoryId(storyId).stream().map(mapper::toResponse).toList();
    }

    public NoticeResponseTo update(NoticeRequestTo request) {
        Notice entity = get(request.id());
        entity.setStoryId(request.storyId());
        entity.setContent(request.content());
        if (request.state() != null) {
            entity.setState(request.state());
        }
        return mapper.toResponse(repository.save(entity));
    }

    public void delete(Long id) {
        repository.delete(get(id));
    }

    private Notice get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Notice", id));
    }
}
