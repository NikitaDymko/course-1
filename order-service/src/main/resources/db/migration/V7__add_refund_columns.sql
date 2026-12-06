-- Возврат денег по оплаченному заказу (статус REFUNDED).
-- Отмена до оплаты (CANCELLED) эти поля не заполняет.

ALTER TABLE t_orders
    ADD COLUMN refund_number VARCHAR(255) NULL,
    ADD COLUMN refunded_at DATETIME(6) NULL;
