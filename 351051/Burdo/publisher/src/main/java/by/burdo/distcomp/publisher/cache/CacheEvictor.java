package by.burdo.distcomp.publisher.cache;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;

/**
 * Evicts entries that cascading deletes remove behind the caching annotations (posts and unused stickers of a
 * deleted news, news of a deleted editor).
 * <p>
 * Inside a transaction the entry is evicted at once and once more after commit, so a concurrent read that
 * cached the old row before the commit does not survive it.
 */
@Component
public class CacheEvictor {

    private final CacheManager cacheManager;
    private final CacheErrorHandler errorHandler;

    public CacheEvictor(CacheManager cacheManager, CacheErrorHandler errorHandler) {
        this.cacheManager = cacheManager;
        this.errorHandler = errorHandler;
    }

    public void evict(String cacheName, Long id) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            throw new IllegalArgumentException("Unknown cache " + cacheName);
        }
        evictQuietly(cache, id);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evictQuietly(cache, id);
                }
            });
        }
    }

    public void evictAll(String cacheName, Collection<Long> ids) {
        ids.forEach(id -> evict(cacheName, id));
    }

    private void evictQuietly(Cache cache, Long id) {
        try {
            cache.evict(id);
        } catch (RuntimeException exception) {
            errorHandler.handleCacheEvictError(exception, cache, id);
        }
    }
}
