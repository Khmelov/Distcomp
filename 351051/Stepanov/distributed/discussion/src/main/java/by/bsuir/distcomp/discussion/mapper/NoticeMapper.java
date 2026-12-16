package by.bsuir.distcomp.discussion.mapper;

import by.bsuir.distcomp.discussion.dto.NoticeRequestTo;
import by.bsuir.distcomp.discussion.dto.NoticeResponseTo;
import by.bsuir.distcomp.discussion.entity.Notice;
import by.bsuir.distcomp.discussion.entity.NoticeState;
import org.springframework.stereotype.Component;


@Component
public class NoticeMapper {

    public Notice toEntity(NoticeRequestTo request) {
        Notice message = new Notice();
        message.setId(request.id() != null ? request.id() : java.util.concurrent.ThreadLocalRandom.current().nextLong(1, 1L << 52));
        message.setStoryId(request.storyId());
        message.setContent(request.content());
        message.setState(request.state() != null ? request.state() : NoticeState.PENDING.name());
        return message;
    }

    public NoticeResponseTo toResponse(Notice message) {
        return new NoticeResponseTo(message.getId(), message.getStoryId(),
                                     message.getContent(), message.getState());
    }
}
