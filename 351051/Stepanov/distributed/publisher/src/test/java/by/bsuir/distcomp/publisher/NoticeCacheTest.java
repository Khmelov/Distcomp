package by.bsuir.distcomp.publisher;

import by.bsuir.distcomp.publisher.dto.NoticeResponseTo;
import by.bsuir.distcomp.publisher.kafka.NoticeProducer;
import by.bsuir.distcomp.publisher.service.DiscussionClient;
import by.bsuir.distcomp.publisher.service.NoticeOperations;
import by.bsuir.distcomp.publisher.service.StoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(NoticeCacheTest.Config.class)
@ActiveProfiles("jpa")
class NoticeCacheTest {
    @Configuration
    @EnableCaching
    @Import(DiscussionClient.class)
    static class Config {
        @Bean ConcurrentMapCacheManager cacheManager() { return new ConcurrentMapCacheManager("notices"); }
        @Bean StoryService stories() { return mock(StoryService.class); }
        @Bean NoticeProducer producer() { return mock(NoticeProducer.class); }
    }

    @Test
    void readUsesCacheUntilDeletion(@Autowired NoticeOperations notices, @Autowired NoticeProducer producer) {
        var before = new NoticeResponseTo(7L, 3L, "before");
        var after = new NoticeResponseTo(7L, 3L, "after");
        when(producer.request("GET", 7L, null)).thenReturn(List.of(before)).thenReturn(List.of(after));
        assertEquals(before, notices.findById(7L));
        assertEquals(before, notices.findById(7L));
        verify(producer).request("GET", 7L, null);
        notices.delete(7L);
        assertEquals(after, notices.findById(7L));
        verify(producer, times(2)).request("GET", 7L, null);
    }
}
