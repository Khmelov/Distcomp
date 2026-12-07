package by.bsuir.task310.controller;

import by.bsuir.task310.cache.CacheAside;
import by.bsuir.task310.cache.CacheRegion;
import by.bsuir.task310.dto.TagRequestTo;
import by.bsuir.task310.dto.TagResponseTo;
import by.bsuir.task310.service.TagService;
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
@RequestMapping({"/api/v1.0/tags", "/api/v1.0/tags/"})
public class TagController {
    private final TagService service;
    private final CacheAside cache;

    public TagController(TagService service, CacheAside cache) {
        this.service = service;
        this.cache = cache;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TagResponseTo create(@RequestBody TagRequestTo request) {
        return service.create(request);
    }

    @GetMapping
    public List<TagResponseTo> findAll() {
        return cache.collection(CacheRegion.TAG, TagResponseTo.class, service::findAll);
    }

    @GetMapping("/{id}")
    public TagResponseTo findById(@PathVariable long id) {
        return cache.item(CacheRegion.TAG, id, TagResponseTo.class, () -> service.findById(id));
    }

    @PutMapping
    public TagResponseTo update(@RequestBody TagRequestTo request) {
        return service.update(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
