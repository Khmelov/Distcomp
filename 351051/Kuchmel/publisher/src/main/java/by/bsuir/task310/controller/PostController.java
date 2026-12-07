package by.bsuir.task310.controller;

import by.bsuir.task310.cache.CacheAside;
import by.bsuir.task310.cache.CacheRegion;
import by.bsuir.task310.dto.PostRequestTo;
import by.bsuir.task310.dto.PostState;
import by.bsuir.task310.dto.PostResponseTo;
import by.bsuir.task310.service.PostService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/v1.0/posts", "/api/v1.0/posts/"})
public class PostController {
    private final PostService service;
    private final CacheAside cache;

    public PostController(PostService service, CacheAside cache) {
        this.service = service;
        this.cache = cache;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponseTo create(@RequestBody PostRequestTo request) {
        return service.create(request);
    }

    @GetMapping
    public List<PostResponseTo> findAll() {
        return cache.collection(CacheRegion.POST, PostResponseTo.class, service::findAll,
                posts -> posts.stream().noneMatch(post -> post.state() == PostState.PENDING));
    }

    @GetMapping("/{id}")
    public PostResponseTo findById(@PathVariable long id) {
        return cache.item(CacheRegion.POST, id, PostResponseTo.class, () -> service.findById(id),
                post -> post.state() != PostState.PENDING);
    }

    @PutMapping
    public PostResponseTo update(@RequestBody PostRequestTo request) {
        return service.update(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
