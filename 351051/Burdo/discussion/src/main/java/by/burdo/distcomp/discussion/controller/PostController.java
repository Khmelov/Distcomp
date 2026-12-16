package by.burdo.distcomp.discussion.controller;

import by.burdo.distcomp.discussion.dto.request.PostRequestTo;
import by.burdo.distcomp.discussion.dto.response.PostResponseTo;
import by.burdo.distcomp.discussion.service.PostService;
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
@RequestMapping(ApiPaths.V1 + "/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping
    public List<PostResponseTo> findAll(@RequestParam(required = false) Long newsId) {
        return newsId == null ? postService.findAll() : postService.findByNewsId(newsId);
    }

    @GetMapping("/{id}")
    public PostResponseTo findById(@PathVariable Long id) {
        return postService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponseTo create(@RequestBody PostRequestTo request) {
        return postService.create(request.id(), request);
    }

    @PutMapping
    public PostResponseTo update(@RequestBody PostRequestTo request) {
        return postService.update(request.id(), request);
    }

    @PutMapping("/{id}")
    public PostResponseTo update(@PathVariable Long id, @RequestBody PostRequestTo request) {
        return postService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        postService.delete(id);
    }

    @DeleteMapping(params = "newsId")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteByNewsId(@RequestParam Long newsId) {
        postService.deleteByNewsId(newsId);
    }
}
