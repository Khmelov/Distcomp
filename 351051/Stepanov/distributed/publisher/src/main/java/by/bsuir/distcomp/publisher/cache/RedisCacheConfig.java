package by.bsuir.distcomp.publisher.cache;

import by.bsuir.distcomp.publisher.dto.TagResponseTo;
import by.bsuir.distcomp.publisher.dto.StoryResponseTo;
import by.bsuir.distcomp.publisher.dto.WriterResponseTo;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Кеширование данных на основе Redis (Task350).
 *
 * Кеш размещается во внешнем хранилище, а не в памяти приложения: это позволяет
 * запускать несколько экземпляров модуля publisher, разделяющих один кеш, — иначе
 * каждый экземпляр имел бы собственную копию данных, и они расходились бы между собой.
 *
 * Значения сериализуются в JSON. Применён типизированный сериализатор
 * Jackson2JsonRedisSerializer, которому для каждого кеша указан конкретный тип значения.
 * Универсальный GenericJackson2JsonRedisSerializer здесь неприменим: объекты передачи
 * данных объявлены как record, то есть являются final-классами, а режим типизации
 * NON_FINAL не добавляет к ним сведений о классе — при чтении такой объект
 * восстанавливается как LinkedHashMap и приведение к типу DTO завершается ошибкой.
 * Указание типа для каждого кеша решает задачу и одновременно исключает уязвимость
 * десериализации, связанную с записью имени класса в общедоступное хранилище.
 */
@Configuration
@EnableCaching
@Profile("redis")
public class RedisCacheConfig {

    public static final String WRITERS = "writers";
    public static final String WRITERS_LIST = "writersList";
    public static final String STORIES = "stories";
    public static final String STORIES_LIST = "storiesList";
    public static final String TAGS = "tags";
    public static final String TAGS_LIST = "tagsList";

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        ObjectMapper mapper = new ObjectMapper();

        Map<String, RedisCacheConfiguration> caches = new HashMap<>();
        caches.put("notices", typed(mapper, mapper.constructType(by.bsuir.distcomp.publisher.dto.NoticeResponseTo.class),
                                    Duration.ofMinutes(5)));
        caches.put(WRITERS, typed(mapper, mapper.constructType(WriterResponseTo.class),
                                Duration.ofMinutes(30)));
        caches.put(WRITERS_LIST, typed(mapper, listOf(mapper, WriterResponseTo.class),
                                     Duration.ofMinutes(30)));
        caches.put(STORIES, typed(mapper, mapper.constructType(StoryResponseTo.class),
                                 Duration.ofMinutes(5)));
        caches.put(STORIES_LIST, typed(mapper, listOf(mapper, StoryResponseTo.class),
                                      Duration.ofMinutes(5)));
        caches.put(TAGS, typed(mapper, mapper.constructType(TagResponseTo.class),
                               Duration.ofHours(1)));
        caches.put(TAGS_LIST, typed(mapper, listOf(mapper, TagResponseTo.class),
                                    Duration.ofHours(1)));

        return RedisCacheManager.builder(factory)
                .cacheDefaults(typed(mapper, mapper.constructType(Object.class),
                                     Duration.ofMinutes(10)))
                .withInitialCacheConfigurations(caches)
                .transactionAware()
                .build();
    }

    private static JavaType listOf(ObjectMapper mapper, Class<?> element) {
        return mapper.getTypeFactory().constructCollectionType(List.class, element);
    }

    /** Конфигурация кеша с сериализатором, связанным с конкретным типом значения. */
    private static RedisCacheConfiguration typed(ObjectMapper mapper, JavaType type, Duration ttl) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new Jackson2JsonRedisSerializer<>(mapper, type)));
    }
}
