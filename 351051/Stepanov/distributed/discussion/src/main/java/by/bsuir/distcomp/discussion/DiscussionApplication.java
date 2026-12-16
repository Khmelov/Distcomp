package by.bsuir.distcomp.discussion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Модуль discussion: хранение сообщений в Cassandra, модерация через Kafka. */
@SpringBootApplication
public class DiscussionApplication {
    public static void main(String[] args) {
        SpringApplication.run(DiscussionApplication.class, args);
    }
}
