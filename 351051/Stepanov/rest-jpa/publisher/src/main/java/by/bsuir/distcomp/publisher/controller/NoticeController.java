package by.bsuir.distcomp.publisher.controller;

import by.bsuir.distcomp.publisher.dto.NoticeRequestTo;
import by.bsuir.distcomp.publisher.dto.NoticeResponseTo;
import by.bsuir.distcomp.publisher.service.NoticeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import by.bsuir.distcomp.publisher.repository.Selection;
import java.util.List;

@RestController
@RequestMapping("/api/v1.0/notices")
public class NoticeController {

    private final NoticeService service;

    public NoticeController(NoticeService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<NoticeResponseTo> create(@Valid @RequestBody NoticeRequestTo request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<NoticeResponseTo> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping
    public ResponseEntity<List<NoticeResponseTo>> findAll(@ModelAttribute Selection selection) {
        boolean unfiltered = selection.q() == null && selection.page() == null
                && selection.size() == null && selection.sort() == null;
        return ResponseEntity.ok(unfiltered ? service.findAll() : service.select(selection));
    }

    @PutMapping
    public ResponseEntity<NoticeResponseTo> update(@Valid @RequestBody NoticeRequestTo request) {
        return ResponseEntity.ok(service.update(request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<NoticeResponseTo> patch(@PathVariable Long id,
                                                @RequestBody NoticeRequestTo request) {
        return ResponseEntity.ok(service.patch(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
