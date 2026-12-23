package org.example.publisher;

import org.example.publisher.model.Editor;
import org.example.publisher.model.Issue;
import org.example.publisher.model.Label;
import org.example.publisher.model.Message;
import org.example.publisher.repository.CrudRepository;
import org.example.publisher.repository.InMemoryRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class PublisherApplication {

    public static void main(String[] args) {
        SpringApplication.run(PublisherApplication.class, args);
    }

    @Bean
    public CrudRepository<Editor> editorRepository() {
        InMemoryRepository<Editor> repository = new InMemoryRepository<>(Editor::getId, Editor::setId);
        Editor editor = new Editor();
        editor.setLogin("romnsrg@gmail.com");
        editor.setPassword("password123");
        editor.setFirstname("Роман");
        editor.setLastname("Бельский");
        repository.save(editor);
        return repository;
    }

    @Bean
    public CrudRepository<Issue> issueRepository() {
        return new InMemoryRepository<>(Issue::getId, Issue::setId);
    }

    @Bean
    public CrudRepository<Label> labelRepository() {
        return new InMemoryRepository<>(Label::getId, Label::setId);
    }

    @Bean
    public CrudRepository<Message> messageRepository() {
        return new InMemoryRepository<>(Message::getId, Message::setId);
    }
}
