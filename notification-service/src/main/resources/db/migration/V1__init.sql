-- Идемпотентность обработки сообщений на уровне БД.
-- Первичный ключ message_id не даёт обработать одно сообщение Kafka дважды.
CREATE TABLE t_processed_messages (
    message_id VARCHAR(255) NOT NULL,
    processed_at DATETIME NOT NULL,
    PRIMARY KEY (message_id)
);
