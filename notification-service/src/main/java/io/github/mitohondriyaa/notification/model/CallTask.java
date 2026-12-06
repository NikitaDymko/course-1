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
 * Задание на звонок клиенту. Создаётся при переходе заказа в статус ACCEPTED
 * или при невозможности отправить уведомление.
 * Хранится в MySQL (таблица {@code t_call_tasks}).
 */
@Entity
@Table(name = "t_call_tasks")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CallTask {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", nullable = false)
    private String orderNumber;

    @Column(name = "phone")
    private String phone;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "reason")
    private String reason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "done", nullable = false)
    private boolean done;

    /**
     * Конструктор без идентификатора: используется при создании нового задания.
     */
    public CallTask(
        String orderNumber,
        String phone,
        String firstName,
        String lastName,
        String reason,
        LocalDateTime createdAt,
        boolean done
    ) {
        this.orderNumber = orderNumber;
        this.phone = phone;
        this.firstName = firstName;
        this.lastName = lastName;
        this.reason = reason;
        this.createdAt = createdAt;
        this.done = done;
    }
}
