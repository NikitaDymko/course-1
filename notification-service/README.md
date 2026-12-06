# 📬 Notification Service

Сервис уведомлений. Слушает события заказов и остатков, отправляет письма, ведёт журнал уведомлений и список задач на обзвон клиентов.

## 📋 Назначение

- Отправка email по событиям (`inventory-reserved`, `inventory-rejected`, `order-status-changed`, `order-issued`)
- Журнал отправленных уведомлений (MySQL, таблица `t_notification_records`)
- Задачи на обзвон клиентов при отказе в резерве (MySQL, таблица `t_call_tasks`)
- Идемпотентность обработки сообщений через MySQL (таблица `t_processed_messages`)
- REST API для просмотра журнала и задач

## ⚙️ Технологии

- Java 21, Spring Boot 3.5.3 (Spring MVC)
- Spring Data JPA + MySQL (идемпотентность, журнал уведомлений, задачи на обзвон)
- Flyway (миграции схемы БД, `src/main/resources/db/migration`)
- Spring Mail (SMTP)
- Spring Security (OAuth2 JWT Resource Server)
- Confluent Kafka + Schema Registry (Avro)
- springdoc-openapi (Swagger UI)

## 🔌 API

Базовый путь: `/api/notification`

| Метод | Путь | Описание | Требуемая роль |
|-------|------|----------|----------------|
| `GET` | `/api/notification/journal?page=&size=` | Журнал уведомлений (постранично) | `SELLER`, `MANAGER` |
| `GET` | `/api/notification/journal/{orderNumber}` | Журнал по номеру заказа | `SELLER`, `MANAGER` |
| `GET` | `/api/notification/call-tasks?page=&size=` | Задачи на обзвон (постранично) | `SELLER`, `MANAGER` |

### Пагинация

`/api/notification/journal` и `/api/notification/call-tasks` принимают `?page=0&size=20` (нумерация страниц с нуля, `size` по умолчанию 20, максимум 100) и возвращают объект `PageResponse`:

```json
{
  "content": [ { "orderNumber": "bb360f3a-...", "type": "ORDER_STATUS_CHANGED" } ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

`/api/notification/journal/{orderNumber}` по-прежнему возвращает обычный массив.

### Запись журнала

```json
{
  "orderNumber": "bb360f3a-6dbe-454f-a3d1-97acc23278e9",
  "type": "ORDER_STATUS_CHANGED",
  "recipient": "buyer@example.com",
  "subject": "Статус заказа изменён",
  "sentAt": "2026-11-22T20:27:24"
}
```

### Задача на обзвон

```json
{
  "orderNumber": "bb360f3a-6dbe-454f-a3d1-97acc23278e9",
  "phone": "+79000000000",
  "firstName": "Иван",
  "lastName": "Петров",
  "reason": "Нет товара на складе",
  "createdAt": "2026-11-22T20:27:24",
  "done": false
}
```

## 📨 Kafka

| Направление | Топик | Схема |
|-------------|-------|-------|
| consume | `inventory-reserved` | `avro/inventory-reserved.avsc` |
| consume | `inventory-rejected` | `avro/inventory-rejected.avsc` |
| consume | `order-status-changed` | `avro/order-status-changed.avsc` |
| consume | `order-issued` | `avro/order-issued.avsc` |

Ошибки обработки логируются через [`DefaultErrorHandler`](src/main/java/io/github/mitohondriyaa/notification/config/KafkaConfig.java:18) (без DLQ — учебный проект).

## ⚙️ Переменные окружения

| Переменная | Описание | По умолчанию |
|------------|----------|--------------|
| `DB_HOST` | Хост MySQL (идемпотентность, журнал, задачи) | `localhost` |
| `DB_PORT` | Порт MySQL | `3308` |
| `DB_USERNAME` | Пользователь MySQL | `root` |
| `DB_PASSWORD` | Пароль MySQL | `password` |
| `MAIL_HOST` | SMTP-хост | `sandbox.smtp.mailtrap.io` |
| `MAIL_PORT` | SMTP-порт | `2525` |
| `MAIL_USERNAME` | SMTP-пользователь | — |
| `MAIL_PASSWORD` | SMTP-пароль | — |
| `AUTH_SERVER_URL` | URL Keycloak | `http://localhost:8088` |
| `AUTH_SERVER_REALM` | Realm Keycloak | `microservices-realm` |
| `KAFKA_BOOTSTRAP_SERVERS` | Брокеры Kafka | `localhost:29092,localhost:29093` |
| `SCHEMA_REGISTRY_URL` | Schema Registry | `http://localhost:8085` |

## 🚀 Запуск

```bash
./mvnw spring-boot:run
```

Порт — `8083`. Swagger UI: `http://localhost:8083/swagger-ui.html`.

## 🧪 Тесты

```bash
./mvnw test
```

Testcontainers: MySQL, Kafka, Schema Registry.
