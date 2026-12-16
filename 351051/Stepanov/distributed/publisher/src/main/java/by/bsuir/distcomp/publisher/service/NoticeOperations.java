package by.bsuir.distcomp.publisher.service;

import by.bsuir.distcomp.publisher.dto.NoticeRequestTo;
import by.bsuir.distcomp.publisher.dto.NoticeResponseTo;
import java.util.List;

public interface NoticeOperations {
    NoticeResponseTo create(NoticeRequestTo request);
    NoticeResponseTo update(NoticeRequestTo request);
    NoticeResponseTo patch(Long id, NoticeRequestTo request);
    NoticeResponseTo findById(Long id);
    List<NoticeResponseTo> findAll();
    void delete(Long id);
}
