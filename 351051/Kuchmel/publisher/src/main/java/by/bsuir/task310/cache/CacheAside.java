package by.bsuir.task310.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ConcurrentMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

@Component
public class CacheAside {
    private static final Logger LOG = LoggerFactory.getLogger(CacheAside.class);
    private static final RedisScript<List> READ = RedisScript.of("""
            local generation = redis.call('GET', KEYS[1])
            if not generation then
                generation = ARGV[1]
                redis.call('SET', KEYS[1], generation)
            end
            if redis.call('HGET', KEYS[2], 'generation') == generation then
                return {generation, redis.call('HGET', KEYS[2], 'payload') or ''}
            end
            return {generation, ''}
            """, List.class);
    private static final RedisScript<Long> STORE = RedisScript.of("""
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            redis.call('HSET', KEYS[2], 'generation', ARGV[1], 'payload', ARGV[2])
            redis.call('PEXPIRE', KEYS[2], ARGV[3])
            return 1
            """, Long.class);
    private static final RedisScript<Long> INVALIDATE = RedisScript.of("""
            redis.call('SET', KEYS[1], ARGV[1])
            for i = 2, #KEYS do redis.call('DEL', KEYS[i]) end
            return 1
            """, Long.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final String ttlMillis;
    private final ConcurrentMap<CacheRegion, UUID> pending = new ConcurrentHashMap<>();

    public CacheAside(StringRedisTemplate redis, ObjectMapper json, @Value("${app.cache.ttl}") Duration ttl) {
        this.redis = redis;
        this.json = json;
        this.ttlMillis = Long.toString(ttl.toMillis());
    }

    public <T> T item(CacheRegion region, long id, Class<T> type, Supplier<T> load) {
        return item(region, id, type, load, value -> true);
    }

    public <T> T item(CacheRegion region, long id, Class<T> type, Supplier<T> load, Predicate<T> cacheable) {
        return resolve(region, region.itemKey(id), json.constructType(type), load, cacheable, region == CacheRegion.POST);
    }

    public <T> List<T> collection(CacheRegion region, Class<T> type, Supplier<List<T>> load) {
        return collection(region, type, load, value -> true);
    }

    public <T> List<T> collection(CacheRegion region, Class<T> type, Supplier<List<T>> load,
                                  Predicate<List<T>> cacheable) {
        JavaType listType = json.getTypeFactory().constructCollectionType(List.class, type);
        return resolve(region, region.collectionKey(), listType, load, cacheable, false);
    }

    public void invalidateAfterCommit(CacheRegion region, Long id) {
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    invalidate(region, id);
                }
            });
        } else {
            invalidate(region, id);
        }
    }

    private <T> T resolve(CacheRegion region, String key, JavaType type, Supplier<T> load,
                          Predicate<T> cacheable, boolean retryOnInvalidation) {
        UUID failed = pending.get(region);
        if (failed != null) {
            if (!invalidate(region, null)) {
                return load.get();
            }
            pending.remove(region, failed);
            if (pending.containsKey(region)) {
                return load.get();
            }
        }
        List<String> keys = List.of(region.generationKey(), key);
        List<?> snapshot;
        try {
            snapshot = redis.execute(READ, keys, UUID.randomUUID().toString());
        } catch (DataAccessException exception) {
            LOG.debug("Redis read failed for {}", key, exception);
            return load.get();
        }
        if (snapshot == null || snapshot.size() != 2 || !(snapshot.get(0) instanceof String generation)) {
            return load.get();
        }

        if (snapshot.get(1) instanceof String payload && !payload.isEmpty()) {
            try {
                T cached = json.readValue(payload, type);
                if (cached != null && cacheable.test(cached)) {
                    return cached;
                }
            } catch (JsonProcessingException exception) {
                LOG.debug("Unreadable Redis payload for {}", key, exception);
            }
        }

        T result = load.get();
        if (result != null && cacheable.test(result)) {
            try {
                Long stored = redis.execute(STORE, keys, generation, json.writeValueAsString(result), ttlMillis);
                if (retryOnInvalidation && Long.valueOf(0).equals(stored)) {
                    return resolve(region, key, type, load, cacheable, false);
                }
            } catch (DataAccessException | JsonProcessingException exception) {
                LOG.debug("Redis write failed for {}", key, exception);
            }
        }
        return result;
    }

    private boolean invalidate(CacheRegion region, Long id) {
        List<String> keys = id == null ? List.of(region.generationKey(), region.collectionKey())
                : List.of(region.generationKey(), region.collectionKey(), region.itemKey(id));
        try {
            redis.execute(INVALIDATE, keys, UUID.randomUUID().toString());
            return true;
        } catch (DataAccessException exception) {
            pending.put(region, UUID.randomUUID());
            LOG.debug("Redis invalidation failed for {}", region, exception);
            return false;
        }
    }
}
