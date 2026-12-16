package by.bsuir.distcomp.publisher.mapper;

import by.bsuir.distcomp.publisher.dto.StoryRequestTo;
import by.bsuir.distcomp.publisher.dto.StoryResponseTo;
import by.bsuir.distcomp.publisher.entity.Story;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class StoryMapper implements EntityMapper<Story, StoryRequestTo, StoryResponseTo> {

    @Override
    public Story toEntity(StoryRequestTo r) {
        Story t = new Story();
        t.setId(r.id());
        t.setCreated(LocalDateTime.now());
        update(t, r);
        return t;
    }

    @Override
    public StoryResponseTo toResponse(Story t) {
        return new StoryResponseTo(t.getId(),
                                   t.getWriter() == null ? null : t.getWriter().getId(),
                                   t.getTitle(), t.getContent());
    }

    @Override
    public void update(Story t, StoryRequestTo r) {
        t.setTitle(r.title());
        t.setContent(r.content());
        t.setModified(LocalDateTime.now());
    }
}
