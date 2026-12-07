package by.bsuir.discussion.controller;

import by.bsuir.discussion.dto.PostRequestTo;
import by.bsuir.discussion.dto.PostResponseTo;
import by.bsuir.discussion.service.PostService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/v1.0/posts", "/api/v1.0/posts/"})
public class PostController {
    private final PostService service;

    public PostController(PostService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponseTo create(@RequestBody PostRequestTo request) {
        return service.create(request);
    }

    @GetMapping
    public List<PostResponseTo> findAll() {
        return service.findAll();
    }

    @GetMapping("/exists")
    public boolean hasPosts(@RequestParam long issueId) {
        return service.hasPosts(issueId);
    }

    @GetMapping("/{id}")
    public PostResponseTo findById(@PathVariable long id) {
        return service.findById(id);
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
