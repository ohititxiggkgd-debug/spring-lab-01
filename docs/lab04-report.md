# Лабораторная работа №4 — отчёт (черновик)

**Тема:** Сквозная функциональность со Spring AOP: аспекты логирования, замера времени и аудита
**Студент:** Мырзабасов Ерасыл, IS-2501 · **Вариант:** 7 — ограничение частоты вызовов (`@RateLimit(perMinute = 5)`)
**Ветка:** `lab04`

## 1. Цель
Вынести сквозную функциональность в аспекты: объявить pointcut'ы на AspectJ, применить все пять видов advice, управлять порядком аспектов через `@Order`, связать advice с пользовательской аннотацией, увидеть механизм прокси и self-invocation.

## 2. Листинги
`aspect/Pointcuts.java`, `aspect/LoggingAspect.java`, `aspect/TimingAspect.java`, `aspect/AuditAspect.java`, `audit/Audited.java`, `service/CatalogService.java`, вариант: `ratelimit/RateLimit.java`, `aspect/RateLimitAspect.java`.

В Spring Boot 4 стартер `spring-boot-starter-aop` переименован в **`spring-boot-starter-aspectj`** — он и подключён в pom.xml.

## 3. Порядок записей для GET /api/lab4/items?limit=5
```
[AUDIT] start CATALOG_LIST at 2026-...Z args=[5]      ← 1. AuditAspect @Order(1) — первый на входе
[LOG] -> CatalogService.findAll(..) args=[5]          ← 2. LoggingAspect @Order(2)
[TIME] SLOW: CatalogService.findAll(..) — 30x ms      ← 3. TimingAspect @Order(3) — последний на входе, первый на выходе
[LOG] <- findAll returned [Item no. 1, ...]           ← 4. обратный путь
[AUDIT] CATALOG_LIST success                          ← 5. AuditAspect закрывается последним
```
Правило: **меньше значение `@Order` — выше приоритет**: такой аспект первым входит и последним выходит. Проверено тестом `CatalogServiceAopTest.aspectsRunInTheDeclaredOrder`.

## 4. Вызов с исключением: DELETE /api/lab4/item/0
```
[AUDIT] start CATALOG_REMOVE at ...
[LOG] -> CatalogService.remove(..) args=[0]
[TIME] CatalogService.remove(..) — 0 ms
[LOG] x- remove threw IllegalArgumentException: Invalid identifier: 0
[AUDIT] CATALOG_REMOVE failure: Invalid identifier: 0
```
Сработал `@AfterThrowing`, а не `@AfterReturning`; исключение не подавлено (ответ — 500).

## 5. Прокси: GET /api/lab4/proxy
```json
{"className":"kz.iitu.springlab.service.CatalogService$$SpringCGLIB$$0",
 "superClass":"CatalogService","isAopProxy":"true","isCglib":"true"}
```
Бин — не сам `CatalogService`, а сгенерированный CGLIB-подкласс-прокси; суффикс `$$SpringCGLIB$$0` — признак такого подкласса. Spring Boot по умолчанию использует CGLIB (`spring.aop.proxy-target-class=true`), потому что так можно проксировать классы без интерфейсов и внедрять бин по типу класса.

## 6. Self-invocation
| Вызов | Записей аудита ожидается | Записей аудита фактически |
|---|---|---|
| DELETE /api/lab4/item/5 (внешний вызов remove) | 1 | 1 |
| GET /api/lab4/remove-twice/5 (два self-invocation) | 2 (наивно) | 0 |
| Сколько раз сработал LoggingAspect во втором случае | — | 1 (только для removeTwice) |

**Почему:** советы навешаны на прокси. Внешний вызов идёт через прокси → advice срабатывают. Внутри `removeTwice` вызов `remove(id)` — это `this.remove(...)`, где `this` — исходный объект, а не прокси, поэтому advice не срабатывают.
**Исправление:** внедрена ссылка на собственный прокси `@Autowired @Lazy CatalogService self;` и вызовы `self.remove(...)` — метод `removeTwiceFixed`, эндпоинт `GET /api/lab4/remove-twice-fixed/5`: после исправления — две записи `[AUDIT] start CATALOG_REMOVE`. Проверено тестом `selfInvocationBypassesTheProxyAndSelfReferenceFixesIt`.

## 7. Индивидуальное задание — вариант 7: Rate limiting
- Аннотация `@RateLimit(perMinute = 5)` (`@Retention(RUNTIME)`), стоит на `CatalogService.findById`.
- `RateLimitAspect` — `@Around("@annotation(rateLimit)")`, скользящее окно в одну минуту на метод (`ConcurrentHashMap<String, Deque<Long>>`). Превышение → `RateLimitExceededException` (`@ResponseStatus(429 TOO_MANY_REQUESTS)`).
- `@Order(0)` — проверка лимита идёт раньше аудита/логирования/замера.
- `GET /api/lab4/rate-limit` — сколько вызовов каждого метода использовано в текущей минуте.

Демонстрация: 5 раз `GET /api/lab4/item/1` → 200; 6-й → **429 Too Many Requests**; через минуту снова 200. Лог: `[RATE] CatalogService.findById(..) call 5/5`, затем `[RATE] ... refused`. Автотест: `sixthCallWithinAMinuteIsRefused`.

## 8. Ответы на вопросы
- **Pointcut** — «где» (выражение выбирает join point'ы), **advice** — «что делать». `within(kz.iitu.springlab.service..*)` — все методы классов пакета service и подпакетов; `execution(public * *(..))` — любой публичный метод; `serviceOperation()` — их пересечение.
- `returning = "result"` / `throwing = "ex"` связывают возвращаемое значение / исключение с параметром advice с тем же именем.
- Без `proceed()` целевой метод не выполнится, а вызывающий получит `null`.
- `@annotation(audited)` — совпадает с методами, помеченными `@Audited`, и передаёт экземпляр аннотации в параметр `audited`; поэтому нужен `@Retention(RUNTIME)`.
- Spring AOP перехватывает только вызовы методов бинов через прокси: не перехватываются self-invocation, private/final методы, объекты, созданные через `new`.

## 9. Выводы
Сквозные задачи (логирование, замер, аудит, ограничение частоты) вынесены из бизнес-кода в аспекты: сервис остаётся чистым, поведение включается аннотацией или pointcut'ом и меняется в одном месте. Порядок аспектов управляется `@Order`, а ограничение прокси (self-invocation) нужно учитывать при проектировании.
