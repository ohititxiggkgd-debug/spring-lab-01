# Базовая часть лабораторных 6–9 (необходима для лаб 10, 12, 13)

Заданий лаб 6–9 в наборе не было, но лабы 10, 12 и 13 опираются на их результат
(«Flyway owns the schema», PostgreSQL, сущности, problem details из лабы 7). Поэтому в ветке `lab10`
первым коммитом добавлен минимальный базис:

| Что | Где |
|---|---|
| Spring Data JPA + PostgreSQL | `pom.xml`, `application.yml` (`DB_URL`, `DB_USER`, `DB_PASSWORD`) |
| Flyway — владелец схемы, Hibernate только `validate` | `db/migration/V1..V4` |
| Сущности `Book`, `Review`, перечисление `Genre` | пакеты `catalog`, `review` |
| DTO вместо сущностей в API (`BookDto`, `ReviewDto`) | `catalog`, `review` |
| Bean Validation на входе (`BookRequest`, `ReviewRequest`) | `@Valid` в контроллерах |
| Ошибки как RFC 9457 problem details (лаба 7) | `web/ApiExceptionHandler` |
| `CatalogueService` (поиск по каталогу), `ReviewService` | для вариантов 8 в лабах 12 и 13 |
| Локальная база | `compose.yaml` → `docker compose up -d` |

Запуск локально:
```
docker compose up -d          # PostgreSQL 17 на localhost:5432, база springlab / springlab / springlab
mvnw.cmd spring-boot:run
```
