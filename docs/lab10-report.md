# Лабораторная работа №10 — отчёт (черновик)

**Тема:** Подсистема безопасности: Spring Security, форма входа, пользователи в БД, BCrypt, роли, CSRF
**Студент:** Мырзабасов Ерасыл, IS-2501 · **Вариант:** 7 — Remember-me (постоянный вход через таблицу токенов)
**Ветка:** `lab10` (первый коммит ветки — базис лаб 6–9: JPA, PostgreSQL, Flyway; см. `docs/labs06-09-baseline.md`)

## 1. Цель
Закрыть приложение: каталог спрашивает, кто вы; пользователи берутся из таблицы, пароли хранятся как BCrypt-хеши; обычный пользователь не попадает в админку; проверено, что форма без CSRF-токена отклоняется.

Запуск: `docker compose up -d`, затем `mvnw.cmd spring-boot:run`. Пользователи: `user / user123`, `admin / admin123` (учебные пароли).

## 2. Задание 1.2 — до какой-либо настройки
| Что проверяем | Наблюдение |
|---|---|
| Открыть /books | редирект 302 на `/login` — стандартная сгенерированная форма входа |
| Логин и пароль | логин `user`, пароль — случайный UUID в журнале |
| `curl -i localhost:8080/api/books` | `401 Unauthorized`, заголовок `WWW-Authenticate: Basic realm="Realm"` |
| Строка «Using generated security password» | `Using generated security password: 6f1c…` + предупреждение, что это только для разработки |

Одна зависимость — и всё закрыто: автоконфигурация публикует цепочку фильтров «всё требует аутентификации» и `InMemoryUserDetailsManager` с одним пользователем.

## 3. Задание 1.4 — URL без правила
После собственной цепочки (in-memory `{noop}user123`) запрос к `/nowhere` от вошедшего пользователя → **403**: последним правилом стоит `anyRequest().denyAll()` — всё, что не описано, закрыто. (In-memory менеджер из задания 1 удалён в задании 2.)

## 4. Листинги
- `security/SecurityConfiguration.java` — `SecurityFilterChain`, `PasswordEncoder` (BCrypt), `PersistentTokenRepository` (вариант 7)
- `security/DatabaseUserDetailsService.java`, `AppUser`, `AppUserRepository`
- `db/migration/V5__security.sql`, `V6__remember_me.sql`
- `security/MethodSecurityConfiguration.java` + `@PreAuthorize("hasRole('ADMIN')")` на `BookService.delete`

Правила (порядок важен — побеждает первое совпадение):
```java
.requestMatchers("/", "/index.html", "/login", "/css/**", "/error").permitAll()
.requestMatchers("/actuator/health").permitAll()
.requestMatchers(HttpMethod.GET, "/books/**").hasAnyRole("USER", "ADMIN")
.requestMatchers("/books/**").hasRole("ADMIN")            // создание/изменение/удаление
.requestMatchers("/admin/**").hasRole("ADMIN")
.requestMatchers(HttpMethod.GET, "/api/books/**").hasAnyRole("USER", "ADMIN")
.requestMatchers(HttpMethod.POST, "/api/books/*/reviews").hasAnyRole("USER", "ADMIN")
.requestMatchers("/api/**", "/actuator/**").hasRole("ADMIN")
.anyRequest().denyAll()
```
Дополнительно включён `httpBasic()` — для запросов к JSON API из curl.

## 5. Задание 2.4 — пользователи в БД
| Вопрос | Ответ | Как проверено |
|---|---|---|
| `select username, password_hash from app_user;` | `admin | $2a$10$YOYR…`, `user | $2a$10$pxfR…` | psql / IDE |
| Одинаковы ли два хеша одного пароля? | Нет: `$2a$10$pxfR…` и `$2a$10$jl7e…` — оба от `user123` | `PasswordHashGenerator` запускался дважды; тест `onlyBcryptHashesAreStored` |
| Длина хеша и префикс `$2a$10$` | 60 символов; `2a` — версия алгоритма BCrypt, `10` — cost: 2¹⁰ раундов, далее 22 символа соли и 31 символ хеша | |
| `enabled = false` | вход отклоняется: «User is disabled» (`DisabledException`) | `update app_user set enabled=false where username='user'` |

## 6. Задание 3.4 — матрица доступа
| Запрос | Аноним | user | admin |
|---|---|---|---|
| GET / | 200 | 200 | 200 |
| GET /books | 302 → /login | 200 | 200 |
| POST /books (создание) | 302 → /login (с токеном) | 403 | 302 → /books (создано) |
| GET /admin | 302 → /login | 403 | 200 |
| GET /nowhere (нет правила) | 302 → /login | 403 | 403 |

Аноним, запросивший защищённое, получает **редирект на вход**; вошедший пользователь без роли — **403**. Оба ответа формирует `ExceptionTranslationFilter`: при `AccessDeniedException` он проверяет, анонимна ли аутентификация — если да, запускает `AuthenticationEntryPoint` (форма входа), иначе вызывает `AccessDeniedHandler` (403). Вся матрица проверяется тестом `SecurityRulesTest`.

**Зачем `@PreAuthorize` на сервисе:** URL-правило защищает только конкретный путь. Если кто-то добавит, например, `DELETE /api/v2/books/{id}` или вызовет `BookService.delete` из планировщика/другого контроллера, URL-правило это не поймает, а аннотация на методе сработает при любом вызове через прокси.

## 7. Задание 4 — CSRF
Скрытое поле в исходном коде страницы /books: `<input type="hidden" name="_csrf" value="Xy3k…"/>` — его вставляет Thymeleaf (`th:action` + `CsrfRequestDataValueProcessor`), значение хранится в HTTP-сессии (`HttpSessionCsrfTokenRepository`).
```
# 1. вход, cookie сессии сохраняем (сначала нужно взять токен со страницы /login)
curl -i -c cookies.txt -b cookies.txt localhost:8080/login            → 200, в форме _csrf
curl -i -c cookies.txt -b cookies.txt -X POST localhost:8080/login -d "username=admin&password=admin123&_csrf=<token>"  → 302 /
# 2. POST с сессией, но БЕЗ токена
curl -i -b cookies.txt -X POST localhost:8080/books -d "title=Forged&genre=NOVEL&year=2020"   → 403 Forbidden
# 3. тот же запрос с токеном со страницы
curl -i -b cookies.txt -X POST localhost:8080/books -d "title=Genuine&genre=NOVEL&year=2020&_csrf=<token>"  → 302 /books
```
Сторонний сайт не может прочитать токен со страницы: браузерная политика одного источника (same-origin policy) не даёт чужому скрипту читать ответ с нашего домена — он может только *отправить* запрос с нашей cookie, но не знает токена. Проверено тестом `postWithoutTheCsrfTokenIsForbidden`.

## 8. Индивидуальное задание — вариант 7: Remember-me
- Таблица `persistent_logins` (миграция **V6**, а не правка V5).
- `JdbcTokenRepositoryImpl` + `http.rememberMe(...)` с `tokenValiditySeconds = 14 дней`.
- На стандартной форме входа появился флажок «Remember me on this computer».
- После входа с флажком браузер получает cookie **`remember-me`** с `Max-Age=1209600` (14 дней) и `HttpOnly`, а в `persistent_logins` появляется строка (series, token, last_used). После закрытия браузера / удаления `JSESSIONID` пользователь входит автоматически; при каждом таком входе токен ротируется. Выход (`/logout`) удаляет строку и cookie.
- Тест `rememberMeIssuesAPersistentCookieAndStoresTheToken`.

> 📷 DevTools → Application → Cookies: `remember-me`, срок действия; `select * from persistent_logins;`

## 9. Ответы на вопросы защиты (кратко)
1. Spring Security — цепочка сервлет-фильтров **перед** `DispatcherServlet`: запрос может быть отклонён до контроллера.
2. До настройки всё было закрыто автоконфигурацией (см. п.2).
3. `GET /books/42` совпадает с `requestMatchers(HttpMethod.GET, "/books/**").hasAnyRole("USER","ADMIN")`.
4. `denyAll()` — забытый эндпоинт закрыт, а не открыт («secure by default»).
5. `hasRole("ADMIN")` проверяет `ROLE_ADMIN`, `hasAuthority("ADMIN")` — ровно `ADMIN`. Использован `hasRole`, префикс добавляет `UserDetailsService`.
6. `UserDetailsService` (кто это и какие права) и `PasswordEncoder` (тот ли пароль).
7. В `password_hash` — BCrypt-хеш с солью и cost; самих паролей нет.
8. У каждого хеша своя случайная соль.
9. `10` — cost factor (2¹⁰ итераций); выбирают так, чтобы проверка шла ~0,5–1 с на целевом сервере.
10. SHA-256 очень быстрый — перебор миллиардов вариантов в секунду на GPU; нет встроенной соли и настраиваемой «медленности».
11. Чтобы не раскрывать, существует ли логин (перебор пользователей).
12. `ExceptionTranslationFilter`: аноним → entry point (редирект), аутентифицированный → 403.
13. См. п.6 — другой путь к тому же сервису.
14. Нет — `sec:authorize` только скрывает элементы; запрос всё равно можно отправить curl'ом.
15. Поле вставил Thymeleaf; значение хранится в сессии на сервере.
16. 403; `InvalidCsrfTokenException`/`MissingCsrfTokenException` → `AccessDeniedHandler`.
17. Same-origin policy.
18. POST, PUT, PATCH, DELETE; GET не должен менять состояние (безопасный метод).
19. Если клиент не использует cookie-аутентификацию (например, токен в заголовке `Authorization`) — браузер не отправит его автоматически. «Это REST API» само по себе не аргумент: если API принимает сессионную cookie, CSRF возможен.
20. Пароль к БД в открытом виде, ключи API/секреты JWT, файл `.env`, дампы базы.
21. A01 Broken Access Control, A04 Cryptographic Failures (хеши паролей), A07 Authentication Failures; не покрыто — например, A03 Software Supply Chain Failures.

## 10. Выводы
В чужой конфигурации безопасности я бы в первую очередь проверил: последнее правило (`denyAll`, а не `permitAll`), порядок правил, отсутствие `{noop}` и `csrf().disable()`, наличие проверок на уровне методов, а не только в шаблоне.
