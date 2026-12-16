package by.burdo.distcomp.publisher.controller;

import by.burdo.distcomp.publisher.dto.request.StickerRequestTo;
import by.burdo.distcomp.publisher.dto.response.StickerResponseTo;
import by.burdo.distcomp.publisher.service.StickerService;
import org.springframework.data.domain.Pageable;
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
@RequestMapping(ApiPaths.V1 + "/stickers")
public class StickerController {

    private final StickerService stickerService;

    public StickerController(StickerService stickerService) {
        this.stickerService = stickerService;
    }

    @GetMapping
    public List<StickerResponseTo> findAll(Pageable pageable) {
        return stickerService.findAll(pageable);
    }

    @GetMapping("/{id}")
    public StickerResponseTo findById(@PathVariable Long id) {
        return stickerService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StickerResponseTo create(@RequestBody StickerRequestTo request) {
        return stickerService.create(request);
    }

    @PutMapping
    public StickerResponseTo update(@RequestBody StickerRequestTo request) {
        return stickerService.update(request.id(), request);
    }

    @PutMapping("/{id}")
    public StickerResponseTo update(@PathVariable Long id, @RequestBody StickerRequestTo request) {
        return stickerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        stickerService.delete(id);
    }
}
