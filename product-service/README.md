# 🛒 Product Service

Сервис каталога товаров. Хранит товары в MongoDB, кэширует их в Redis и публикует события об изменениях в Kafka через transactional outbox (коллекция `outbox` в MongoDB).

## 📋 Назначение

- CRUD по товарам (SKU, наименование, описание, цена, гарантия)
- Поиск по префиксу SKU
- Выдача цены товара для order-service
- Публикация событий `product-created` и `product-deleted` для inventory-service
- Кэширование и счётчик обращений в Redis
- Надёжная публикация событий через transactional outbox (коллекция `outbox`)

## ⚙️ Технологии

- Java 21, Spring Boot 3.5.3 (Spring MVC)
- Spring Data MongoDB (товары + outbox)
- Spring Data Redis (кэш + счётчик)
- Transactional outbox + планировщик публикации (`@Scheduled`)
- Spring Security (OAuth2 JWT Resource Server)
- Confluent Kafka + Schema Registry (Avro)
- springdoc-openapi (Swagger UI)

## 🔌 API

Базовый путь: `/api/product`

| Метод | Путь | Описание | Требуемая роль |
|-------|------|----------|----------------|
| `POST` | `/api/product` | Создать товар | `PRODUCT_MANAGER` |
| `GET` | `/api/product?page=&size=` | Список товаров (постранично) | любой аутентифицированный |
| `GET` | `/api/product/search?prefix=&page=&size=` | Поиск по префиксу SKU (постранично) | любой аутентифицированный |
| `GET` | `/api/product/{id}` | Товар по идентификатору | любой аутентифицированный |
| `PUT` | `/api/product/{id}` | Обновить товар | `PRODUCT_MANAGER` |
| `DELETE` | `/api/product/{id}` | Удалить товар | `PRODUCT_MANAGER` |
| `GET` | `/api/product/price/{id}` | Цена товара | любой аутентифицированный |

### Пагинация

Списочные эндпоинты принимают `?page=0&size=20` (нумерация страниц с нуля, `size` по умолчанию 20, максимум 100) и возвращают объект `PageResponse`:

```json
{
  "content": [ { "id": "...", "sku": "SKU-001", "name": "Ноутбук" } ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

### Модель товара

```json
{
  "id": "6b03467ed20a43ccdd88f1d2",
  "sku": "SKU-001",
  "name": "Ноутбук",
  "description": "15 дюймов, 16 ГБ RAM",
  "price": 4999.00,
  "warrantyMonths": 24
}
```

Ограничения валидации: `sku`, `name`, `description` — не пустые; `price >= 1.0`; `warrantyMonths >= 0`.

### Пример создания

```bash
curl -X POST http://localhost:9000/api/product \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "sku": "SKU-001",
    "name": "Ноутбук",
    "description": "15 дюймов, 16 ГБ RAM",
    "price": 4999.00,
    "warrantyMonths": 24
  }'
```

## 📨 Kafka

| Направление | Топик | Схема |
|-------------|-------|-------|
| produce | `product-created` | `avro/product-created.avsc` |
| produce | `product-deleted` | `avro/product-deleted.avsc` |

Исходящие события сначала сохраняются в коллекцию `outbox` в MongoDB, а затем публикуются в Kafka отдельным планировщиком (`OutboxPublisher`). Заголовок `messageId` переносится в сообщение для идемпотентной обработки на стороне потребителей.

## ⚙️ Переменные окружения

| Переменная | Описание | По умолчанию |
|------------|----------|--------------|
| `DB_HOST` | Хост MongoDB | `localhost` |
| `DB_PORT` | Порт MongoDB | `27017` |
| `DB_USERNAME` | Пользователь MongoDB | `root` |
| `DB_PASSWORD` | Пароль MongoDB | `password` |
| `REDIS_HOST` | Хост Redis (кэш товаров и счётчик обращений) | `localhost` |
| `REDIS_PORT` | Порт Redis | `6379` |
| `AUTH_SERVER_URL` | URL Keycloak | `http://localhost:8088` |
| `AUTH_SERVER_REALM` | Realm Keycloak | `microservices-realm` |
| `KAFKA_BOOTSTRAP_SERVERS` | Брокеры Kafka | `localhost:29092,localhost:29093` |
| `SCHEMA_REGISTRY_URL` | Schema Registry | `http://localhost:8085` |

## 🚀 Запуск

```bash
./mvnw spring-boot:run
```

Порт по умолчанию — `8080`. Swagger UI: `http://localhost:8080/swagger-ui.html`.

## 🧪 Тесты

```bash
./mvnw test
```

Используются Testcontainers (MongoDB, Redis, Kafka, Schema Registry).
