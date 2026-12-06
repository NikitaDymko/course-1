-- Журнал уведомлений и задачи на обзвон клиентов.

CREATE TABLE t_notification_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_number VARCHAR(255) NOT NULL,
    type VARCHAR(64) NOT NULL,
    recipient VARCHAR(255),
    subject VARCHAR(512),
    sent_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_notification_records_order_number (order_number)
);

CREATE TABLE t_call_tasks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_number VARCHAR(255) NOT NULL,
    phone VARCHAR(64),
    first_name VARCHAR(255),
    last_name VARCHAR(255),
    reason VARCHAR(512),
    created_at DATETIME NOT NULL,
    done BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    INDEX idx_call_tasks_order_number (order_number)
);
