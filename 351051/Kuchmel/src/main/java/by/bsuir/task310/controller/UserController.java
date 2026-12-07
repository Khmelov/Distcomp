package by.bsuir.task310.controller;

import by.bsuir.task310.dto.UserRequestTo;
import by.bsuir.task310.dto.UserResponseTo;
import by.bsuir.task310.service.UserService;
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
@RequestMapping({"/api/v1.0/users", "/api/v1.0/users/"})
public class UserController {
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseTo create(@RequestBody UserRequestTo request) {
        return service.create(request);
    }

    @GetMapping
    public List<UserResponseTo> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public UserResponseTo findById(@PathVariable long id) {
        return service.findById(id);
    }

    @PutMapping
    public UserResponseTo update(@RequestBody UserRequestTo request) {
        return service.update(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
