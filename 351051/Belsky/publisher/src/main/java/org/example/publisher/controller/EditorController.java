package org.example.publisher.controller;

import org.example.publisher.dto.EditorRequestTo;
import org.example.publisher.dto.EditorResponseTo;
import org.example.publisher.service.EditorService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1.0/editors")
public class EditorController {
    private final EditorService svc;

    public EditorController(EditorService svc) {
        this.svc = svc;
    }

    @GetMapping
    public List<EditorResponseTo> list(@PageableDefault(size = 1000) Pageable pageable) {
        return svc.findAll(pageable);
    }

    @GetMapping("/{id}")
    public EditorResponseTo one(@PathVariable Long id) {
        return svc.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EditorResponseTo add(@RequestBody EditorRequestTo body) {
        return svc.create(body);
    }

    @PutMapping
    public EditorResponseTo change(@RequestBody EditorRequestTo body) {
        return svc.update(body.id(), body);
    }

    @PutMapping("/{id}")
    public EditorResponseTo changeById(@PathVariable Long id, @RequestBody EditorRequestTo body) {
        return svc.update(id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        svc.delete(id);
    }
}
