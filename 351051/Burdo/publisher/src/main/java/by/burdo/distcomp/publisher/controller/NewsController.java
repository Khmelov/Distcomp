package by.burdo.distcomp.publisher.controller;

import by.burdo.distcomp.publisher.dto.request.NewsRequestTo;
import by.burdo.distcomp.publisher.dto.request.NewsSearchFilter;
import by.burdo.distcomp.publisher.dto.response.EditorResponseTo;
import by.burdo.distcomp.publisher.dto.response.NewsResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.dto.response.StickerResponseTo;
import by.burdo.distcomp.publisher.service.NewsService;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.V1 + "/news")
public class NewsController {

    private final NewsService newsService;

    public NewsController(NewsService newsService) {
        this.newsService = newsService;
    }

    @GetMapping
    public List<NewsResponseTo> findAll(@ModelAttribute NewsSearchFilter filter, Pageable pageable) {
        return newsService.findAll(filter, pageable);
    }

    @GetMapping("/{id}")
    public NewsResponseTo findById(@PathVariable Long id) {
        return newsService.findById(id);
    }

    @GetMapping("/{id}/editor")
    public EditorResponseTo findEditor(@PathVariable Long id) {
        return newsService.findEditorByNewsId(id);
    }

    @GetMapping("/{id}/stickers")
    public List<StickerResponseTo> findStickers(@PathVariable Long id) {
        return newsService.findStickersByNewsId(id);
    }

    @GetMapping("/{id}/posts")
    public List<PostResponseTo> findPosts(@PathVariable Long id) {
        return newsService.findPostsByNewsId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NewsResponseTo create(@RequestBody NewsRequestTo request) {
        return newsService.create(request);
    }

    @PutMapping
    public NewsResponseTo update(@RequestBody NewsRequestTo request) {
        return newsService.update(request.id(), request);
    }

    @PutMapping("/{id}")
    public NewsResponseTo update(@PathVariable Long id, @RequestBody NewsRequestTo request) {
        return newsService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        newsService.delete(id);
    }
}
