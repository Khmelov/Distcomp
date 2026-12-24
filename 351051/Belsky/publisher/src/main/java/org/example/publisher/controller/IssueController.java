package org.example.publisher.controller;

import org.example.publisher.dto.IssueRequestTo;
import org.example.publisher.dto.IssueResponseTo;
import org.example.publisher.service.IssueService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1.0/issues")
public class IssueController {
    private final IssueService svc;

    public IssueController(IssueService svc) {
        this.svc = svc;
    }

    @GetMapping
    public List<IssueResponseTo> list(@PageableDefault(size = 1000) Pageable pageable) {
        return svc.findAll(pageable);
    }

    @GetMapping("/{id}")
    public IssueResponseTo one(@PathVariable Long id) {
        return svc.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssueResponseTo add(@RequestBody IssueRequestTo body) {
        return svc.create(body);
    }

    @PutMapping
    public IssueResponseTo change(@RequestBody IssueRequestTo body) {
        return svc.update(body.id(), body);
    }

    @PutMapping("/{id}")
    public IssueResponseTo changeById(@PathVariable Long id, @RequestBody IssueRequestTo body) {
        return svc.update(id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        svc.delete(id);
    }
}
