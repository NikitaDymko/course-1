package io.github.mitohondriyaa.notification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Запись журнала уведомлений. Хранится в MySQL (таблица {@code t_notification_records}).
 */
@Entity
@Table(name = "t_notification_records")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", nullable = false)
    private String orderNumber;

    @Column(name = "type", nullable = false)
    private String type;

    @Column(name = "recipient")
    private String recipient;

    @Column(name = "subject")
    private String subject;

    @Column(name = "sent_at", nullable = false)
    private LocalDateTime sentAt;

    /**
     * Конструктор без идентификатора: используется при записи новой записи журнала.
     */
    public NotificationRecord(
        String orderNumber,
        String type,
        String recipient,
        String subject,
        LocalDateTime sentAt
    ) {
        this.orderNumber = orderNumber;
        this.type = type;
        this.recipient = recipient;
        this.subject = subject;
        this.sentAt = sentAt;
    }
}
