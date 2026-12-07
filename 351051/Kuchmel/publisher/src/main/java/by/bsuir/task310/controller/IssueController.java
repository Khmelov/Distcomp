package by.bsuir.task310.controller;

import by.bsuir.task310.cache.CacheAside;
import by.bsuir.task310.cache.CacheRegion;
import by.bsuir.task310.dto.IssueRequestTo;
import by.bsuir.task310.dto.IssueResponseTo;
import by.bsuir.task310.service.IssueService;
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
@RequestMapping({"/api/v1.0/issues", "/api/v1.0/issues/"})
public class IssueController {
    private final IssueService service;
    private final CacheAside cache;

    public IssueController(IssueService service, CacheAside cache) {
        this.service = service;
        this.cache = cache;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssueResponseTo create(@RequestBody IssueRequestTo request) {
        return service.create(request);
    }

    @GetMapping
    public List<IssueResponseTo> findAll() {
        return cache.collection(CacheRegion.ISSUE, IssueResponseTo.class, service::findAll);
    }

    @GetMapping("/{id}")
    public IssueResponseTo findById(@PathVariable long id) {
        return cache.item(CacheRegion.ISSUE, id, IssueResponseTo.class, () -> service.findById(id));
    }

    @PutMapping
    public IssueResponseTo update(@RequestBody IssueRequestTo request) {
        return service.update(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
