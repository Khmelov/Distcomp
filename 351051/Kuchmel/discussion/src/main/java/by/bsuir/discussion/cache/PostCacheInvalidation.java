package by.bsuir.discussion.cache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class PostCacheInvalidation {
    private static final Logger LOG = LoggerFactory.getLogger(PostCacheInvalidation.class);
    private static final String GENERATION = "task350:post:generation";
    private static final String COLLECTION = "task350:post:all:id-asc";
    private static final RedisScript<Long> INVALIDATE = RedisScript.of("""
            redis.call('SET', KEYS[1], ARGV[1])
            for i = 2, #KEYS do redis.call('DEL', KEYS[i]) end
            return 1
            """, Long.class);

    private final StringRedisTemplate redis;
    private final AtomicBoolean pending = new AtomicBoolean();

    public PostCacheInvalidation(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void changed(long id) {
        invalidate(List.of(GENERATION, COLLECTION, "task350:post:id:" + id));
    }

    @Scheduled(fixedDelay = 1000)
    void retryFailedInvalidation() {
        if (pending.getAndSet(false)) {
            invalidate(List.of(GENERATION, COLLECTION));
        }
    }

    private void invalidate(List<String> keys) {
        try {
            redis.execute(INVALIDATE, keys, UUID.randomUUID().toString());
        } catch (DataAccessException exception) {
            pending.set(true);
            LOG.debug("Redis invalidation failed for posts", exception);
        }
    }
}
