-- Таблица исходящих сообщений для шаблона transactional outbox.
-- Событие записывается в той же транзакции, что и изменение остатка,
-- а отдельный публикатор передаёт его в Kafka.
CREATE TABLE t_outbox (
    id BIGINT NOT NULL AUTO_INCREMENT,
    message_id VARCHAR(64) NOT NULL,
    topic VARCHAR(255) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    payload LONGTEXT NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL,
    published_at DATETIME,
    PRIMARY KEY (id),
    UNIQUE KEY uk_outbox_message_id (message_id)
);

CREATE INDEX idx_outbox_published ON t_outbox (published);
