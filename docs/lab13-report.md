# Лабораторная работа №13 — отчёт (черновик)

**Тема:** Асинхронность, планирование и кэширование: @Async, @Scheduled, Spring Cache (Redis), реактивный эндпоинт на WebFlux, сравнение производительности
**Студент:** Мырзабасов Ерасыл, IS-2501 · **Вариант:** 8 — `ReviewService.forBook` · Redis · @Async «уведомление о новом отзыве» · @Scheduled «очистка устаревших отзывов, fixedDelay 2 мин» · нагрузка **500 мс · пул 20 · конкурентность 200**
**Ветка:** `lab13` · **Замеры:** `docs/lab13-evidence.md` · второй проект: `reactive-demo/`

Запуск: `docker compose up -d` (PostgreSQL + Redis), `mvnw.cmd spring-boot:run`; реактивный проект: `cd reactive-demo && mvnw.cmd spring-boot:run` (порт 8081, Reactor Netty).

## 1. Wait less — кэш (Redis)
- `CacheConfig` с `@EnableCaching` — отдельный конфигурационный класс.
- `ReviewService`: `@CacheConfig(cacheNames = "reviews")`, `@Cacheable(key = "#bookId") forBook(...)` возвращает `List<ReviewDto>` — **DTO (record, Serializable)**, не JPA-сущность.
- Все пути записи вытесняют запись: `add` → `@CacheEvict(key = "#bookId")`, `delete` → `@CacheEvict(key = "#result")` (id книги удалённого отзыва), `BookService.delete` → `@CacheEvict(cacheNames = "reviews", key = "#id")`, плановая очистка → `allEntries = true`.
- `spring.cache.type: redis`, `spring.cache.redis.time-to-live: 10m`.

Демонстрация (`logging.level.org.hibernate.SQL: debug`):
1. `GET /api/books/4/reviews` дважды — первый запрос пишет `select ... from review ...`, второй — **ничего** (ответ из Redis).
2. `POST /api/books/4/reviews` — запись вытеснена; следующий GET снова делает select.
3. Снаружи: `redis-cli KEYS "reviews*"` → `reviews::4`; `redis-cli TTL reviews::4` → ~600 с; или `GET /actuator/caches`.

Тест: `ReviewCacheAsyncTest.secondReadComesFromTheCacheAndAWriteEvictsIt` — проверяет ключ `reviews::<id>` прямо в Redis и его исчезновение после записи и удаления.

## 2. Wait elsewhere — @Async
- `AsyncConfig`: `@EnableAsync`, пул `spring.task.execution`: core 4, max 8, queue 50, префикс `async-`.
- `ReviewNotificationService.newReview(long reviewId)` — `@Async`, `CompletableFuture<Void>`, имитирует почтовый сервер 2 с, пишет имя потока. Передаётся **идентификатор**, а не сущность: метод работает в другом потоке вне транзакции и persistence context вызывающего.
- `POST /api/books/{id}/reviews` отвечает за миллисекунды; в журнале два разных потока: `http-nio-8080-exec-N` (запрос) и `async-1` (уведомление).
- **Сломано специально:** `POST ...?selfInvocation=true` вызывает `newReviewViaSelfInvocation`, который зовёт `newReview` через `this` — мимо прокси, поэтому `@Async` не работает: ответ ждёт ~2 с, в журнале поток запроса. Тест `addingAReviewDoesNotWaitForTheNotification` проверяет оба времени.

## 3. Wait elsewhere — @Scheduled
`ReviewCleanupJob.removeStaleReviews()` — `@Scheduled(fixedDelay = PT2M)`, `@Transactional`, удаляет отзывы старше `app.reviews.retention` (730 дней) и очищает кэш. **fixedDelay**, потому что работа с БД: следующий запуск через 2 минуты после *окончания* предыдущего, запуски не перекрываются. Поток — `sched-1` (`spring.task.scheduling.thread-name-prefix`). Cron не используется, поэтому зона не нужна (для cron указывали бы `zone = "Asia/Almaty"`).

## 4. Make waiting cheap — виртуальные потоки
`GET /api/slow` спит 500 мс и возвращает имя потока. Доступен без входа **только в профиле `perf`** (`app.security.permit-slow: true` в `application-perf.yml`; по умолчанию `false` — закрыт, проверено тестом `SlowEndpointSecurityTest`).
`application-perf.yml`: `server.tomcat.threads.max: 20`.

**Потолок по закону Литтла (до запуска):** пропускная способность = число потоков / время обслуживания = 20 / 0,5 с = **40 запросов/с**. При конкурентности 200 очередь даёт задержку ≈ 200 / 40 = **5 с** на запрос.

Запуск:
```
mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=perf"
hey -n 500 -c 50 http://localhost:8080/api/slow          # прогрев, не учитывается
hey -n 2000 -c 200 http://localhost:8080/api/slow        # замер
# виртуальные потоки — то же, плюс --spring.threads.virtual.enabled=true
```
Скрипт: `scripts/loadtest.sh`; все замеры прогнаны в GitHub Actions (workflow `lab13-loadtest`) — числа в `docs/lab13-evidence.md`.

## 5. WebFlux — `reactive-demo/`
Отдельный проект только со `spring-boot-starter-webflux` (если добавить WebFlux к каталогу, где уже есть MVC, Spring Boot выберет MVC). Три эндпоинта с одной задержкой 500 мс:
- `/slow` — `Mono.delay`: ни один поток не ждёт, ответ формирует таймер (`parallel-N`);
- `/blocking` — `Thread.sleep` **на event loop** (`reactor-http-epoll-N`): ошибка, которую делают при копировании блокирующего кода;
- `/fixed` — тот же `sleep`, но `Mono.fromCallable(...).subscribeOn(Schedulers.boundedElastic())`.

## 6. Ответы на вопросы защиты
1. **Два экземпляра + Caffeine:** B продолжит отдавать старое название до истечения TTL (или вытеснения по размеру) — локальные кэши не согласованы. Поэтому в варианте 8 выбран Redis — общий кэш для всех экземпляров; для Caffeine понадобилась бы рассылка инвалидаций (pub/sub) или короткий TTL.
2. Async-метод выполняется в другом потоке после завершения транзакции вызывающего: сущность будет detached, ленивые поля → `LazyInitializationException`, данные могут быть устаревшими. Id позволяет заново прочитать актуальное состояние.
3. 55 задач при core 4 / max 8 / queue 50: 4 потока берут 4 задачи, следующие 50 идут в очередь, после заполнения очереди создаются потоки до 8 → ещё 1 задача (55 − 4 − 50 = 1) запускается на 5-м потоке. Работают 5, ждут 50. Задачи сверх 8 + 50 = 58 были бы отклонены (`TaskRejectedException`).
4. Потолок 40 req/s; измерено см. evidence (≈ 39,8) — чуть ниже из-за накладных расходов (сериализация, планирование потоков).
5. С виртуальными потоками ограничивает уже не пул Tomcat, а конкурентность клиента (200 / 0,5 с = 400 req/s) и CPU. Если бы `/api/slow` ходил в PostgreSQL — ограничением стал бы пул соединений HikariCP (по умолчанию 10) и сама база.
6. Event-loop потоков Netty = число ядер (на раннере 4): 4 / 0,5 с = **8 req/s** — это и наблюдается (≈ 7,5).
7. `boundedElastic` — пул на 10 × ядер = 40 потоков → 40 / 0,5 = **80 req/s**, а не 400: блокирующий вызов по-прежнему занимает поток, мы лишь перенесли его с event loop в ограниченный пул.
8. **За:** `/slow`-подобные эндпоинты (ожидание внешних сервисов) масштабируются без больших пулов. **Против:** весь стек каталога блокирующий (JPA/JDBC, Spring Security на сервлетах, Thymeleaf-формы) — перевод потребует R2DBC и переписывания; виртуальные потоки дают ту же выгоду для ожидания при сохранении простого императивного кода. Для каталога выбрал бы **MVC + виртуальные потоки**.

## 7. Выводы
Кэш убирает повторные запросы к БД, но требует вытеснения на каждом пути записи и общего хранилища при нескольких экземплярах. `@Async` и `@Scheduled` уносят медленную работу с потока запроса, но работают только через прокси. Замеры подтвердили закон Литтла: пул платформенных потоков упирается в 40 req/s, виртуальные потоки и неблокирующий WebFlux дают ≈ 10× больше, а блокирующий код на event loop обрушивает пропускную способность до ≈ 8 req/s.
