package by.bsuir.discussion.service;

import by.bsuir.discussion.cache.PostCacheInvalidation;
import by.bsuir.discussion.dto.PostRequestTo;
import by.bsuir.discussion.dto.PostResponseTo;
import by.bsuir.discussion.dto.PostState;
import by.bsuir.discussion.entity.Post;
import by.bsuir.discussion.exception.ApiException;
import by.bsuir.discussion.mapper.PostMapper;
import by.bsuir.discussion.repository.PostRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

@Service
public class PostService {
    private static final long ID_EPOCH = Instant.parse("2025-01-01T00:00:00Z").toEpochMilli();
    private static final int RANDOM_BITS = 12;
    private static final Pattern WORD_SEPARATOR = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Set<String> STOP_WORDS = Set.of("spam", "scam", "fraud", "спам", "мошенничество");

    private final PostRepository posts;
    private final PostMapper mapper;
    private final RequestValidation validation;
    private final String country;
    private final PostCacheInvalidation cache;

    public PostService(PostRepository posts, PostMapper mapper, RequestValidation validation,
                       PostCacheInvalidation cache, @Value("${app.cassandra.country}") String country) {
        this.posts = posts;
        this.mapper = mapper;
        this.validation = validation;
        this.country = country;
        this.cache = cache;
    }

    public PostResponseTo create(PostRequestTo request) {
        validation.validate(request);
        for (int attempt = 0; attempt < 20; attempt++) {
            long timestamp = Math.max(1, System.currentTimeMillis() - ID_EPOCH);
            long id = (timestamp << RANDOM_BITS) | ThreadLocalRandom.current().nextInt(1 << RANDOM_BITS);
            if (reserveId(id, request.issueId())) {
                Post post = moderated(request, id);
                posts.insertIfAbsent(post);
                cache.changed(id);
                posts.markMaterialized(id);
                return mapper.toResponse(post);
            }
        }
        throw new ApiException(50302, "Could not reserve a post identifier");
    }

    public boolean reserveId(long id, long issueId) {
        return posts.findById(country, id).isEmpty() && posts.reserveId(id, issueId);
    }

    public void completeCreation(long id, PostRequestTo request) {
        validation.validate(request);
        PostRepository.Reservation reserved = posts.reservation(id)
                .orElseThrow(() -> new ApiException(40900, "Post identifier was not reserved"));
        if (reserved.issueId() == null || !reserved.issueId().equals(request.issueId())) {
            throw new ApiException(40900, "Post identifier was reserved for another issue");
        }
        if (!reserved.materialized()) {
            posts.insertIfAbsent(moderated(request, id));
            cache.changed(id);
            posts.markMaterialized(id);
        }
    }

    public long locate(long id) {
        return posts.findById(country, id).map(Post::issueId)
                .or(() -> posts.reservation(id).map(PostRepository.Reservation::issueId))
                .orElseThrow(() -> new ApiException(40404, "Post not found"));
    }

    public List<PostResponseTo> findAll() {
        return posts.findAll(country).stream().sorted(Comparator.comparingLong(Post::id))
                .map(mapper::toResponse).toList();
    }

    public PostResponseTo findById(long id) {
        return mapper.toResponse(requirePost(id));
    }

    public PostResponseTo update(PostRequestTo request) {
        validation.validate(request);
        validation.requireId(request.id());
        Post current = requirePost(request.id());
        Post updated = moderated(request, current.id());
        posts.markMaterialized(current.id());
        if (!posts.update(current, updated)) {
            throw concurrentChange(current.id());
        }
        return mapper.toResponse(updated);
    }

    public PostResponseTo updateFromKafka(PostRequestTo request) {
        PostResponseTo updated = update(request);
        cache.changed(updated.id());
        return updated;
    }

    public void delete(long id) {
        Post current = requirePost(id);
        posts.markMaterialized(id);
        if (!posts.delete(current)) {
            throw concurrentChange(id);
        }
        cache.changed(id);
    }

    public boolean hasPosts(long issueId) {
        return posts.hasPosts(country, issueId);
    }

    private Post moderated(PostRequestTo request, long id) {
        boolean declined = WORD_SEPARATOR.splitAsStream(request.content().toLowerCase(Locale.ROOT))
                .anyMatch(STOP_WORDS::contains);
        return mapper.toEntity(request, country, id, declined ? PostState.DELCINE : PostState.APPROVE);
    }

    private Post requirePost(long id) {
        return posts.findById(country, id).orElseThrow(() -> new ApiException(40404, "Post not found"));
    }

    private ApiException concurrentChange(long id) {
        return posts.findById(country, id).isEmpty()
                ? new ApiException(40404, "Post not found")
                : new ApiException(40900, "Post changed concurrently");
    }
}
