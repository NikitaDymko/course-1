package io.github.mitohondriyaa.product.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * Коллекция исходящих сообщений для шаблона transactional outbox.
 * В product-service нет реляционной БД, поэтому outbox хранится в MongoDB
 * рядом с товарами. Бизнес-изменение и событие записываются в одну
 * коллекцию, отдельный публикатор передаёт событие в Kafka.
 */
@Document("outbox")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class OutboxEvent {
    @Id
    private String id;

    /** Идентификатор сообщения (заголовок messageId для идемпотентности). */
    private String messageId;

    private String topic;

    private String eventType;

    private String payload;

    private boolean published;

    private LocalDateTime createdAt;

    private LocalDateTime publishedAt;
}
