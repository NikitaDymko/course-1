package io.github.mitohondriyaa.product.repository;

import io.github.mitohondriyaa.product.model.OutboxEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface OutboxRepository extends MongoRepository<OutboxEvent, String> {
    List<OutboxEvent> findTop100ByPublishedFalseOrderByIdAsc();
}
