package io.github.mitohondriyaa.product.service;

import io.github.mitohondriyaa.product.model.OutboxEvent;
import io.github.mitohondriyaa.product.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import org.apache.avro.Schema;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.io.JsonEncoder;
import org.apache.avro.specific.SpecificDatumWriter;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Запись события в outbox вместо прямой отправки в Kafka.
 * Событие сохраняется в MongoDB в той же операции, что и бизнес-изменение,
 * а публикатор позже передаёт его в Kafka.
 */
@Service
@RequiredArgsConstructor
public class OutboxService {
    private final OutboxRepository outboxRepository;

    public void save(String topic, String eventType, Object payload) {
        OutboxEvent event = new OutboxEvent();
        event.setMessageId(UUID.randomUUID().toString());
        event.setTopic(topic);
        event.setEventType(eventType);
        event.setPayload(toJson(payload));
        event.setPublished(false);
        event.setCreatedAt(LocalDateTime.now());

        outboxRepository.save(event);
    }

    private String toJson(Object payload) {
        if (!(payload instanceof SpecificRecord record)) {
            throw new IllegalStateException("Outbox payload must be an Avro SpecificRecord");
        }

        try {
            Schema schema = record.getSchema();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            JsonEncoder encoder = EncoderFactory.get().jsonEncoder(schema, out);
            new SpecificDatumWriter<SpecificRecord>(schema).write(record, encoder);
            encoder.flush();
            return out.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot serialize outbox payload", e);
        }
    }
}
