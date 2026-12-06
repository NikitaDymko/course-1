# 📦 Inventory Service

Сервис складских остатков. Резервирует товары по событиям заказов, ведёт журнал выдачи и обеспечивает идемпотентность обработки сообщений через MySQL (таблица `t_processed_messages`). Исходящие события публикуются через transactional outbox (таблица `t_outbox`).

## 📋 Назначение

- Хранение остатков по `productId`
- Проверка наличия товара
- Изменение количества вручную
- Автоматическое создание остатка при `product-created`
- Резервирование при `order-placed` (сага) → `inventory-reserved` / `inventory-rejected`
- Возврат остатка при `order-cancelled`
- Списание при `order-issued` + запись в журнал выдачи
- Удаление остатка при `product-deleted`
- Идемпотентность через MySQL (`t_processed_messages`, заголовок `messageId`)
- Надёжная публикация событий через transactional outbox (`t_outbox`)

## ⚙️ Технологии

- Java 21, Spring Boot 3.5.3 (Spring MVC)
- Spring Data JPA + MySQL + Flyway (идемпотентность обработки сообщений, outbox)
- Transactional outbox + планировщик публикации (`@Scheduled`)
- Spring Security (OAuth2 JWT Resource Server)
- Confluent Kafka + Schema Registry (Avro)
- springdoc-openapi (Swagger UI)

## 🔌 API

Базовый путь: `/api/inventory`

| Метод | Путь | Описание | Требуемая роль |
|-------|------|----------|----------------|
| `GET` | `/api/inventory?page=&size=` | Остатки (постранично) | `STOREKEEPER`, `SELLER`, `MANAGER` |
| `GET` | `/api/inventory/{productId}` | Остаток по товару | `STOREKEEPER`, `SELLER`, `MANAGER` |
| `GET` | `/api/inventory/check?productId=&quantity=` | Проверка наличия | `STOREKEEPER`, `SELLER`, `MANAGER` |
| `PUT` | `/api/inventory` | Изменить остаток | `STOREKEEPER`, `MANAGER` |

### Пагинация

`GET /api/inventory` принимает `?page=0&size=20` (нумерация страниц с нуля, `size` по умолчанию 20, максимум 100) и возвращает объект `PageResponse`:

```json
{
  "content": [ { "id": 3, "productId": "6b03467ed20a43ccdd88f1d2", "quantity": 25 } ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

### Модель остатка

```json
{
  "id": 3,
  "productId": "6b03467ed20a43ccdd88f1d2",
  "quantity": 25
}
```

### Пример изменения остатка

```bash
curl -X PUT http://localhost:9000/api/inventory \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{ "productId": "6b03467ed20a43ccdd88f1d2", "quantity": 25 }'
```

## 📨 Kafka

| Направление | Топик | Схема |
|-------------|-------|-------|
| consume | `product-created` | `avro/product-created.avsc` |
| consume | `product-deleted` | `avro/product-deleted.avsc` |
| consume | `order-placed` | `avro/order-placed.avsc` |
| consume | `order-cancelled` | `avro/order-cancelled.avsc` |
| consume | `order-issued` | `avro/order-issued.avsc` |
| produce | `inventory-reserved` | `avro/inventory-reserved.avsc` |
| produce | `inventory-rejected` | `avro/inventory-rejected.avsc` |

Исходящие события сначала сохраняются в таблицу `t_outbox` в той же транзакции, что и изменение остатка, а затем публикуются в Kafka отдельным планировщиком (`OutboxPublisher`). Заголовок `messageId` переносится в сообщение для идемпотентной обработки на стороне потребителей.

## ⚙️ Переменные окружения

| Переменная | Описание | По умолчанию |
|------------|----------|--------------|
| `DB_HOST` | Хост MySQL | `localhost` |
| `DB_PORT` | Порт MySQL | `3307` |
| `DB_USERNAME` | Пользователь MySQL | `root` |
| `DB_PASSWORD` | Пароль MySQL | `password` |
| `AUTH_SERVER_URL` | URL Keycloak | `http://localhost:8088` |
| `AUTH_SERVER_REALM` | Realm Keycloak | `microservices-realm` |
| `KAFKA_BOOTSTRAP_SERVERS` | Брокеры Kafka | `localhost:29092,localhost:29093` |
| `SCHEMA_REGISTRY_URL` | Schema Registry | `http://localhost:8085` |

## 🚀 Запуск

```bash
./mvnw spring-boot:run
```

Порт — `8082`. Swagger UI: `http://localhost:8082/swagger-ui.html`.

## 🧪 Тесты

```bash
./mvnw test
```

Testcontainers: MySQL, Kafka, Schema Registry.
