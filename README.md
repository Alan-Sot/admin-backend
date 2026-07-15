# Admin  API

Бэкенд админки на Spring Boot: авторизация с access/refresh JWT-токенами,
управление пользователями (CRUD) и rate limiting по IP (token bucket через Redis).

## Стек

| Компонент         | Технология                                  |
|--------------------|----------------------------------------------|
| Язык / сборка      | Java 21, Gradle (Kotlin DSL)                 |
| Web / Security     | Spring Boot 3.3, Spring Security, JWT (JJWT) |
| БД                 | PostgreSQL            |
| Кеш / rate limiter | Redis + Bucket4j (алгоритм token bucket)     |
| Тесты              | JUnit 5, Mockito, Testcontainers   |
| Инфраструктура     | Docker, Docker Compose                        |

## Архитектура вкратце

```
Клиент
  │
  ▼
RateLimitFilter        ← 100 запросов/минуту на IP (Bucket4j + Redis, до всей остальной логики)
  │
  ▼
JwtAuthFilter           ← достаёт Authentication из access-токена (если он есть и валиден)
  │
  ▼
Spring Security         ← решает, пускать ли запрос дальше (по ролям USER/ADMIN)
  │
  ▼
Controller → Service → Repository → PostgreSQL
                    └────────────→ Redis (refresh-токены)
```

- **Access-токен** — JWT, живёт 15 минут (настраивается), содержит `userId`, `role`.
- **Refresh-токен** — случайная строка (НЕ JWT), хранится в Redis по ключу
  `refresh:{userId}:{tokenId}` с TTL 30 дней. При каждом `/api/auth/refresh` токен
  **ротируется**: старый удаляется, выдаётся новый — так использованный (например,
  украденный) refresh-токен нельзя применить повторно.
- **Rate limiter** — алгоритм token bucket: у каждого IP есть лимит на 100 токенов,
  пополняется на 100 токенов каждую минуту. Состояние ведра лежит в Redis.

## Быстрый старт (Docker Compose)

```bash
  cp .env.example .env
# при желании поменяйте пароли/секрет в .env

docker compose up --build
```

После старта:
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- Health-check: `http://localhost:8080/actuator/health`

В базе уже есть администратор по умолчанию (создаётся миграцией Liquibase):

```
username: admin
password: Admin123!
```

## Локальный запуск без Docker

1. Поднимите PostgreSQL и Redis локально (либо `docker compose up postgres redis`).
2. Запустите:
   ```bash
   ./gradlew bootRun --args='--spring.profiles.active=local'
   ```
   Профиль `local` ждёт Postgres/Redis на `localhost` (см. `application-local.yml`).

## Переменные окружения

| Переменная            | По умолчанию | Описание                           |
|-------------------------|--------------|------------------------------------|
| `POSTGRES_USER`         | `admin`      | Пользователь БД                    |
| `POSTGRES_PASSWORD`     | `admin`      | Пароль БД                          |
| `JWT_SECRET`             | тестовый     | Секрет для подписи JWT (заменить!) |

Настройки rate limiter'а и TTL токенов — в `application.yml` (`rate-limit.*`, `jwt.*`).

## API

### Авторизация (`/auth`)

| Метод | Путь           | Доступ           | Описание                                   |
|-------|----------------|-------------------|----------------------------------------------|
| POST  | `/auth/login`  | публично          | Логин, выдаёт access + refresh              |
| POST  | `/auth/refresh` | публично          | Обновление токенов (с ротацией refresh)      |
| POST  | `/auth/logout` | публично          | Отзыв конкретного refresh-токена             |
| POST  | `/auth/logout-all` | нужен access-токен| Отзыв всех refresh-токенов пользователя      |

### Администрирование пользователей (`/admin/users`, только роль `ADMIN`)

| Метод  | Путь                | Описание                              |
|--------|---------------------|-----------------------------------------|
| GET    | `/admin/users`      | Список с пагинацией и поиском (`?search=`) |
| GET    | `/admin/users/{id}` | Пользователь по id                      |
| POST   | `/admin/users`      | Создать пользователя                     |
| PUT    | `/admin/users/{id}` | Сменить роль пользователя (тело: `{"role": "ADMIN"}`) |
| DELETE | `/admin/users/{id}` | Удалить пользователя                      |

Полная спецификация — в Swagger UI (`/swagger-ui/index.html`).

### Формат ошибок

Все ошибки возвращаются в едином виде:

```json
{
  "timestamp": "2026-07-10T12:00:00",
  "status": 429,
  "error": "RATE_LIMIT_EXCEEDED",
  "message": "Превышен лимит запросов (100 в минуту), попробуйте позже",
  "details": null
}
```

При превышении лимита дополнительно добавляется заголовок `Retry-After` (секунды).

## Тесты

```bash
  ./gradlew test
```

## Структура проекта

```
src/main/java/com/example/admin/
├── AdminApplication.java     # точка входа
├── config/                   # Security, Redis, RateLimit, Swagger, PasswordEncoder
├── controller/                # REST-контроллеры
├── dto/request, dto/response  # DTO запросов и ответов
├── entity/                    # JPA-сущности
├── repository/                 # Spring Data репозитории
├── security/                  # JWT, UserDetails, фильтр аутентификации
├── ratelimit/                  # Token bucket rate limiter поверх Redis
├── service/                    # Бизнес-логика
└── exception/                   # Кастомные исключения + единый обработчик ошибок

src/main/resources/
├── application.yml, application-local.yml, application-docker.yml
└── db/changelog/                # Liquibase-миграции

src/test/java/...                # Тесты
```

## Автор

Разработчик: github/Alan-Sot
