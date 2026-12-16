package by.bsuir.distcomp.publisher.controller;

import by.bsuir.distcomp.publisher.dto.StoryRequestTo;
import by.bsuir.distcomp.publisher.dto.StoryResponseTo;
import by.bsuir.distcomp.publisher.service.StoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import by.bsuir.distcomp.publisher.repository.Selection;
import java.util.List;

@RestController
@RequestMapping("/api/v1.0/stories")
public class StoryController {

    private final StoryService service;

    public StoryController(StoryService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<StoryResponseTo> create(@Valid @RequestBody StoryRequestTo request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StoryResponseTo> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping
    public ResponseEntity<List<StoryResponseTo>> findAll(@ModelAttribute Selection selection) {
        boolean unfiltered = selection.q() == null && selection.page() == null
                && selection.size() == null && selection.sort() == null;
        return ResponseEntity.ok(unfiltered ? service.findAll() : service.select(selection));
    }

    @PutMapping
    public ResponseEntity<StoryResponseTo> update(@Valid @RequestBody StoryRequestTo request) {
        return ResponseEntity.ok(service.update(request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<StoryResponseTo> patch(@PathVariable Long id,
                                                @RequestBody StoryRequestTo request) {
        return ResponseEntity.ok(service.patch(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
