package org.example.publisher.controller;

import org.example.publisher.dto.MessageRequestTo;
import org.example.publisher.dto.MessageResponseTo;
import org.example.publisher.service.MessageService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1.0/messages")
public class MessageController {
    private final MessageService svc;

    public MessageController(MessageService svc) {
        this.svc = svc;
    }

    @GetMapping
    public List<MessageResponseTo> list(@PageableDefault(size = 1000) Pageable pageable) {
        return svc.findAll(pageable);
    }

    @GetMapping("/{id}")
    public MessageResponseTo one(@PathVariable Long id) {
        return svc.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponseTo add(@RequestBody MessageRequestTo body) {
        return svc.create(body);
    }

    @PutMapping
    public MessageResponseTo change(@RequestBody MessageRequestTo body) {
        return svc.update(body.id(), body);
    }

    @PutMapping("/{id}")
    public MessageResponseTo changeById(@PathVariable Long id, @RequestBody MessageRequestTo body) {
        return svc.update(id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        svc.delete(id);
    }
}
