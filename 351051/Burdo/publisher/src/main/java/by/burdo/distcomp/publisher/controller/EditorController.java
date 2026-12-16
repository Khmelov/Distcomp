package by.burdo.distcomp.publisher.controller;

import by.burdo.distcomp.publisher.dto.request.EditorRequestTo;
import by.burdo.distcomp.publisher.dto.response.EditorResponseTo;
import by.burdo.distcomp.publisher.service.EditorService;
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
@RequestMapping(ApiPaths.V1 + "/editors")
public class EditorController {

    private final EditorService editorService;

    public EditorController(EditorService editorService) {
        this.editorService = editorService;
    }

    @GetMapping
    public List<EditorResponseTo> findAll(Pageable pageable) {
        return editorService.findAll(pageable);
    }

    @GetMapping("/{id}")
    public EditorResponseTo findById(@PathVariable Long id) {
        return editorService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EditorResponseTo create(@RequestBody EditorRequestTo request) {
        return editorService.create(request);
    }

    @PutMapping
    public EditorResponseTo update(@RequestBody EditorRequestTo request) {
        return editorService.update(request.id(), request);
    }

    @PutMapping("/{id}")
    public EditorResponseTo update(@PathVariable Long id, @RequestBody EditorRequestTo request) {
        return editorService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        editorService.delete(id);
    }
}
