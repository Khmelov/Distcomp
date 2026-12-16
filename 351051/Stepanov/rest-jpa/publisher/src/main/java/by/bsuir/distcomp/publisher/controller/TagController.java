package by.bsuir.distcomp.publisher.controller;

import by.bsuir.distcomp.publisher.dto.TagRequestTo;
import by.bsuir.distcomp.publisher.dto.TagResponseTo;
import by.bsuir.distcomp.publisher.service.TagService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import by.bsuir.distcomp.publisher.repository.Selection;
import java.util.List;

@RestController
@RequestMapping("/api/v1.0/tags")
public class TagController {

    private final TagService service;

    public TagController(TagService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TagResponseTo> create(@Valid @RequestBody TagRequestTo request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TagResponseTo> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping
    public ResponseEntity<List<TagResponseTo>> findAll(@ModelAttribute Selection selection) {
        boolean unfiltered = selection.q() == null && selection.page() == null
                && selection.size() == null && selection.sort() == null;
        return ResponseEntity.ok(unfiltered ? service.findAll() : service.select(selection));
    }

    @PutMapping
    public ResponseEntity<TagResponseTo> update(@Valid @RequestBody TagRequestTo request) {
        return ResponseEntity.ok(service.update(request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<TagResponseTo> patch(@PathVariable Long id,
                                                @RequestBody TagRequestTo request) {
        return ResponseEntity.ok(service.patch(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
