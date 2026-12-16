package by.bsuir.distcomp.publisher.kafka;

import by.bsuir.distcomp.publisher.dto.*;
import by.bsuir.distcomp.publisher.exception.NotFoundException;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

@Component
@Profile("kafka")
public class NoticeProducer {
    private final KafkaTemplate<String, ModerationMessage> kafka;
    private final Map<String, CompletableFuture<ModerationMessage>> pending = new ConcurrentHashMap<>();

    public NoticeProducer(KafkaTemplate<String, ModerationMessage> kafka) {
        this.kafka = kafka;
    }

    @KafkaListener(topics = "${publisher.kafka.out-topic:OutTopic}")
    public void reply(ModerationMessage response) {
        var future = pending.get(response.correlation());
        if (future != null) future.complete(response);
    }

    public List<NoticeResponseTo> request(String operation, Long id, NoticeRequestTo body) {
        String correlation = UUID.randomUUID().toString();
        Long story = body == null ? null : body.storyId();
        var message = new ModerationMessage(correlation, operation, id, story,
                body == null ? null : body.content(), "PENDING", List.of());
        var future = new CompletableFuture<ModerationMessage>();
        pending.put(correlation, future);
        try {
            kafka.send("InTopic", String.valueOf(story), message)
                    .whenComplete((sent, error) -> { if (error != null) future.completeExceptionally(error); });
            var response = future.get(1, TimeUnit.SECONDS);
            if ("NOT_FOUND".equals(response.state())) throw new NotFoundException("Notice", id);
            return response.result();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Запрос прерван", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Сервис обсуждений недоступен", e);
        } finally {
            pending.remove(correlation);
        }
    }
}
