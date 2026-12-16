package by.bsuir.distcomp.publisher.controller;

import by.bsuir.distcomp.publisher.dto.WriterRequestTo;
import by.bsuir.distcomp.publisher.dto.WriterResponseTo;
import by.bsuir.distcomp.publisher.service.WriterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import by.bsuir.distcomp.publisher.repository.Selection;
import java.util.List;

@RestController
@RequestMapping("/api/v1.0/writers")
public class WriterController {

    private final WriterService service;

    public WriterController(WriterService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<WriterResponseTo> create(@Valid @RequestBody WriterRequestTo request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WriterResponseTo> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping
    public ResponseEntity<List<WriterResponseTo>> findAll(@ModelAttribute Selection selection) {
        boolean unfiltered = selection.q() == null && selection.page() == null
                && selection.size() == null && selection.sort() == null;
        return ResponseEntity.ok(unfiltered ? service.findAll() : service.select(selection));
    }

    @PutMapping
    public ResponseEntity<WriterResponseTo> update(@Valid @RequestBody WriterRequestTo request) {
        return ResponseEntity.ok(service.update(request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<WriterResponseTo> patch(@PathVariable Long id,
                                                @RequestBody WriterRequestTo request) {
        return ResponseEntity.ok(service.patch(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
