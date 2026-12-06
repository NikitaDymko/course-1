package io.github.mitohondriyaa.order.model;

/**
 * Жизненный цикл заказа.
 *
 * NEW -> ACCEPTED -> AWAITING_PAYMENT -> PAID -> READY -> ISSUED
 * REJECTED  - нет товара на складе
 * CANCELLED - отмена до оплаты (деньги не возвращаются, их не было)
 * REFUNDED  - отмена после оплаты с возвратом денег
 */
public enum OrderStatus {
    NEW,
    ACCEPTED,
    AWAITING_PAYMENT,
    PAID,
    READY,
    ISSUED,
    REJECTED,
    CANCELLED,
    REFUNDED
}
