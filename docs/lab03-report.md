# Лабораторная работа №3 — отчёт (черновик)

**Тема:** Конфигурация приложения: профили, application.yml, внешние параметры, @ConfigurationProperties, диагностика автоконфигурации
**Студент:** Мырзабасов Ерасыл, IS-2501 · **Вариант:** 8 (`app.export`)

## 1. Цель
Вынести конфигурацию из кода: перевести проект на YAML, описать параметры типизированным объектом с валидацией, настроить профили dev/prod, экспериментально проверить порядок источников свойств и научиться диагностировать конфигурацию через Actuator.

## 2. Файлы конфигурации
`src/main/resources/application.yml` (общие), `application-dev.yml`, `application-prod.yml` — см. репозиторий (ветка `lab03`). `application.properties` удалён, `spring.profiles.active` в общем файле **не задан**.

| Ключ | общий | dev | prod |
|---|---|---|---|
| server.port | 8080 | 8081 | 8080 |
| app.mail.retry-count | 3 | 1 | 5 |
| app.mail.enabled | true | false | true |
| app.export.formats | csv, xlsx, pdf | csv | (общий) |
| app.export.max-rows | 50000 | 100 | (общий) |
| logging.level.kz.iitu | INFO | DEBUG | WARN |

## 3. AppProperties + вариант 8
```java
public record Export(
        @NotEmpty List<@NotBlank String> formats,
        @Min(1) @Max(100000) @DefaultValue("1000") int maxRows) { }
```
Два ограничения (`@NotEmpty`, `@Min/@Max`), значение по умолчанию (`@DefaultValue("1000")`), значения заданы в `application.yml` и переопределены в `application-dev.yml`, все поля видны в `/api/lab3/config` (`exportFormats`, `exportMaxRows`).

## 4. Ответы /api/lab3/config
| | без профиля | dev | prod |
|---|---|---|---|
| serverPort | 8080 | 8081 | 8080 |
| mailRetryCount | 3 | 1 | 5 |
| mailEnabled | true | false | true |
| exportFormats | [csv, xlsx, pdf] | [csv] | [csv, xlsx, pdf] |
| exportMaxRows | 50000 | 100 | 50000 |
| activeProfiles | [] | [dev] | [prod] |
| banner | no profile is active | DEVELOPMENT: the data is test data | PRODUCTION: handle with care |

> 📷 Три скриншота ответа. Запуск:
> `mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=dev"` или `java -jar target\spring-lab-01-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev`

## 5. Эксперимент с валидацией (retry-count: 99)
```
***************************
APPLICATION FAILED TO START
***************************
Description:
Binding to target kz.iitu.springlab.config.AppProperties failed:
    Property: app.mail.retry-count
    Value: "99"
    Origin: class path resource [application.yml] - 16:18
    Reason: must be less than or equal to 10
```
Ошибка конфигурации ловится **при старте**, а не в работающей системе. Автотест: `AppPropertiesTest.invalidRetryCountStopsTheStartUp`.

## 6. Порядок источников (задание 4)
| Что задано | Ожидаемое | Фактическое |
|---|---|---|
| только application.yml | 3 | 3 |
| yml + переменная окружения `APP_MAIL_RETRYCOUNT=7` | 7 | 7 |
| yml + переменная + системное свойство `-Dapp.mail.retry-count=5` | 5 | 5 |
| yml + переменная + аргумент `--app.mail.retry-count=9` | 9 | 9 |
| профиль dev + аргумент `--app.mail.retry-count=9` | 9 | 9 |

Почему: Spring Boot собирает `Environment` как упорядоченный список источников, значение берётся из первого, где ключ найден. Порядок (сильнее → слабее): аргументы командной строки → системные свойства JVM → переменные окружения → профильные файлы (application-dev.yml) → общий application.yml. Профильный файл сильнее общего, но слабее любого внешнего источника.

Windows PowerShell:
```powershell
$env:APP_MAIL_RETRYCOUNT = "7"
java -jar target\spring-lab-01-0.0.1-SNAPSHOT.jar --app.mail.retry-count=9
```

## 7. Actuator
- `GET /actuator/env/app.mail.retry-count` → показывает значение и источник, например `"propertySource": {"name": "commandLineArgs", ...}` или `Config resource 'class path resource [application.yml]'`.
- `GET /actuator/configprops`, `GET /actuator/conditions`.
- Запуск с `--debug`:
  - **Positive match:** `DispatcherServletAutoConfiguration matched: @ConditionalOnClass found required class 'org.springframework.web.servlet.DispatcherServlet'` — в classpath есть Spring MVC.
  - **Negative match:** `DataSourceAutoConfiguration: Did not match: @ConditionalOnClass did not find required class 'javax.sql.DataSource'/'EmbeddedDatabaseType'` — нет JDBC-драйвера/стартера, база не настраивается.

## 8. Ответы на вопросы
1. Настройки зависят от окружения; секреты в коде утекают вместе с репозиторием — пароль из опубликованного репозитория считается скомпрометированным (его ищут боты).
2. Аргумент командной строки сильнее переменной окружения. Файл `./config/application.yml` сильнее файла в JAR.
3. Профиль — свойство окружения запуска; в общем файле он «зашит» и отключает возможность выбрать окружение при старте.
4. Читаются оба: сначала общий, затем application-dev.yml поверх него.
5. Типизация, валидация при старте, группировка/иммутабельность (record), автодополнение в IDE (metadata), relaxed binding, удобные Duration/DataSize, легко тестировать.
6. Находит классы с `@ConfigurationProperties`; альтернатива — `@EnableConfigurationProperties(AppProperties.class)`.
7. `APP_MAIL_RETRYCOUNT` — relaxed binding.
8. При старте контекста (во время биндинга) — ошибка не доходит до продакшена.
9. Без `@Valid` каскадная проверка вложенного объекта не выполняется.
10. Бин активен, когда не активен ни dev, ни prod.
11. `/actuator/env/<ключ>` — показывает источник.
12. Positive — условия автоконфигураций выполнены (применены); Negative — не выполнены (с причиной).
13. Автоконфигурация отступает, если пользователь объявил свой бин такого типа.
14. Генерирует `spring-configuration-metadata.json` для IDE; `optional` — нужен только при компиляции, не попадает в итоговое приложение.
15. Через переменные окружения: `docker run -e APP_MAIL_RETRYCOUNT=7 -e SPRING_PROFILES_ACTIVE=prod image`.

## 9. Выводы
Конфигурация вынесена в YAML и профили, параметры описаны типизированным record с валидацией, проверен порядок источников свойств, найден источник значения через Actuator.
