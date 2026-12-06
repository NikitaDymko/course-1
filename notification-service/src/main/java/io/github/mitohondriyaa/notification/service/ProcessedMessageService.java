package io.github.mitohondriyaa.notification.service;

import io.github.mitohondriyaa.notification.model.ProcessedMessage;
import io.github.mitohondriyaa.notification.repository.ProcessedMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Идемпотентность обработки сообщений Kafka на уровне БД.
 *
 * Первичный ключ {@code message_id} гарантирует, что повторная вставка
 * того же сообщения завершится ошибкой целостности, и обработчик
 * пропустит дубликат. В отличие от Redis-ключа с TTL, запись в БД
 * не «протухает» и переживает перезапуск сервиса.
 */
@Service
@RequiredArgsConstructor
public class ProcessedMessageService {
    private final ProcessedMessageRepository processedMessageRepository;

    /**
     * Пытается зафиксировать сообщение как обработанное.
     *
     * @return {@code true}, если сообщение новое и его нужно обработать;
     *         {@code false}, если оно уже было обработано ранее.
     */
    public boolean markProcessed(String messageId) {
        if (messageId == null || messageId.isBlank()) {
            return true;
        }
        if (processedMessageRepository.existsById(messageId)) {
            return false;
        }
        try {
            processedMessageRepository.save(new ProcessedMessage(messageId, LocalDateTime.now()));
            return true;
        } catch (DataIntegrityViolationException e) {
            // Параллельный обработчик успел вставить тот же messageId.
            return false;
        }
    }
}
