package by.bsuir.distcomp.publisher.mapper;

import by.bsuir.distcomp.publisher.dto.NoticeRequestTo;
import by.bsuir.distcomp.publisher.dto.NoticeResponseTo;
import by.bsuir.distcomp.publisher.entity.Notice;
import org.springframework.stereotype.Component;

@Component
public class NoticeMapper implements EntityMapper<Notice, NoticeRequestTo, NoticeResponseTo> {

    @Override
    public Notice toEntity(NoticeRequestTo r) {
        Notice m = new Notice();
        m.setId(r.id());
        update(m, r);
        return m;
    }

    @Override
    public NoticeResponseTo toResponse(Notice m) {
        return new NoticeResponseTo(m.getId(),
                                     m.getStory() == null ? null : m.getStory().getId(),
                                     m.getContent());
    }

    @Override
    public void update(Notice m, NoticeRequestTo r) {
        m.setContent(r.content());
    }
}
