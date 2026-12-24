package org.example.publisher.controller;

import org.example.publisher.dto.LabelRequestTo;
import org.example.publisher.dto.LabelResponseTo;
import org.example.publisher.service.LabelService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1.0/labels")
public class LabelController {
    private final LabelService svc;

    public LabelController(LabelService svc) {
        this.svc = svc;
    }

    @GetMapping
    public List<LabelResponseTo> list(@PageableDefault(size = 1000) Pageable pageable) {
        return svc.findAll(pageable);
    }

    @GetMapping("/{id}")
    public LabelResponseTo one(@PathVariable Long id) {
        return svc.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LabelResponseTo add(@RequestBody LabelRequestTo body) {
        return svc.create(body);
    }

    @PutMapping
    public LabelResponseTo change(@RequestBody LabelRequestTo body) {
        return svc.update(body.id(), body);
    }

    @PutMapping("/{id}")
    public LabelResponseTo changeById(@PathVariable Long id, @RequestBody LabelRequestTo body) {
        return svc.update(id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        svc.delete(id);
    }
}
