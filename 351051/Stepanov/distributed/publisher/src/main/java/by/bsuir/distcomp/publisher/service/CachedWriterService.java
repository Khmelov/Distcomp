package by.bsuir.distcomp.publisher.service;

import by.bsuir.distcomp.publisher.dto.WriterRequestTo;
import by.bsuir.distcomp.publisher.dto.WriterResponseTo;
import by.bsuir.distcomp.publisher.entity.Writer;
import by.bsuir.distcomp.publisher.mapper.WriterMapper;
import by.bsuir.distcomp.publisher.repository.GenericRepository;
import by.bsuir.distcomp.publisher.cache.RedisCacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Кеширующая надстройка над службой пользователей (Task350).
 *
 * Чтение по идентификатору и чтение списка кешируются в отдельных кешах: у них разные
 * типы значений, а сериализатор связан с конкретным типом. Операции изменения обновляют
 * либо удаляют затронутые записи, что исключает выдачу устаревших данных.
 */
@Service
@Primary
@Profile("redis")
public class CachedWriterService extends WriterService {

    public CachedWriterService(GenericRepository<Writer, Long> repository, WriterMapper mapper) {
        super(repository, mapper);
    }

    @Override
    @Cacheable(value = RedisCacheConfig.WRITERS, key = "#id")
    public WriterResponseTo findById(Long id) {
        return super.findById(id);
    }

    @Override
    @Cacheable(value = RedisCacheConfig.WRITERS_LIST, key = "'all'")
    public List<WriterResponseTo> findAll() {
        return super.findAll();
    }

    @Override
    @CacheEvict(value = RedisCacheConfig.WRITERS_LIST, allEntries = true)
    public WriterResponseTo create(WriterRequestTo request) {
        return super.create(request);
    }

    @Override
    @Caching(
            put = @CachePut(value = RedisCacheConfig.WRITERS, key = "#request.id"),
            evict = @CacheEvict(value = RedisCacheConfig.WRITERS_LIST, allEntries = true)
    )
    public WriterResponseTo update(WriterRequestTo request) {
        return super.update(request);
    }

    @Override
    @Caching(
            put = @CachePut(value = RedisCacheConfig.WRITERS, key = "#id"),
            evict = @CacheEvict(value = RedisCacheConfig.WRITERS_LIST, allEntries = true)
    )
    public WriterResponseTo patch(Long id, WriterRequestTo request) {
        return super.patch(id, request);
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = RedisCacheConfig.WRITERS, key = "#id"),
            @CacheEvict(value = RedisCacheConfig.WRITERS_LIST, allEntries = true)
    })
    public void delete(Long id) {
        super.delete(id);
    }
}
