package by.burdo.distcomp.publisher.cache;

import by.burdo.distcomp.publisher.dto.response.EditorResponseTo;
import by.burdo.distcomp.publisher.dto.response.NewsResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.dto.response.StickerResponseTo;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

/**
 * Response DTOs are cached in Redis by id, one cache per entity, as JSON.
 * <p>
 * The caching advice runs outside the transaction advice, so an entry is written only after the transaction
 * has committed, and a cache hit does not open a transaction at all.
 */
@Configuration
@EnableCaching(order = Ordered.HIGHEST_PRECEDENCE)
public class CacheConfig implements CachingConfigurer {

    /**
     * Redis failures are logged and the request is served from the databases.
     */
    @Bean
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler(true);
    }

    @Bean
    public RedisCacheManagerBuilderCustomizer entityCaches(ObjectMapper objectMapper, CacheProperties properties) {
        return builder -> builder
                .withCacheConfiguration(CacheNames.EDITORS,
                        configuration(objectMapper, properties, EditorResponseTo.class))
                .withCacheConfiguration(CacheNames.NEWS,
                        configuration(objectMapper, properties, NewsResponseTo.class))
                .withCacheConfiguration(CacheNames.STICKERS,
                        configuration(objectMapper, properties, StickerResponseTo.class))
                .withCacheConfiguration(CacheNames.POSTS,
                        configuration(objectMapper, properties, PostResponseTo.class))
                .disableCreateOnMissingCache();
    }

    private static RedisCacheConfiguration configuration(ObjectMapper objectMapper, CacheProperties properties,
                                                         Class<?> type) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(properties.ttl())
                .disableCachingNullValues()
                .computePrefixWith(cacheName -> properties.keyPrefix() + cacheName + ":")
                .serializeValuesWith(SerializationPair.fromSerializer(
                        new Jackson2JsonRedisSerializer<>(objectMapper, type)));
    }
}
