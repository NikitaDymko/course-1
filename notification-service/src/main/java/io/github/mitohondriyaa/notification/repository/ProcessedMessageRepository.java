package io.github.mitohondriyaa.notification.repository;

import io.github.mitohondriyaa.notification.model.ProcessedMessage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedMessageRepository extends JpaRepository<ProcessedMessage, String> {
}
