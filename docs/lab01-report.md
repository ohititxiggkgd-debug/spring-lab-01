# Лабораторная работа №1 — отчёт (черновик)

**Дисциплина:** RWPSF 3305 — Web Application Development with Spring Framework
**Тема:** Настройка окружения. Первое приложение Spring Boot через Spring Initializr. Структура проекта
**Студент:** Мырзабасов Ерасыл, группа IS-2501 · **Вариант:** 8 (номер в журнале 7 → 7 mod 12 + 1 = 8)

## 1. Цель
Настроить рабочее окружение Java-разработчика, создать, запустить и опубликовать в Git первое веб-приложение Spring Boot, разобраться в структуре проекта и реализовать REST-эндпоинт.

## 2. Проверка окружения (задание 1)
```
java -version      # openjdk 25 (Temurin)
javac -version
git --version
mvn -version       # необязательно: в проекте есть Maven Wrapper
```
> 📷 Вставить скриншот вывода команд.

## 3. Параметры Spring Initializr (задание 2)
| Параметр | Значение | Обоснование |
|---|---|---|
| Project | Maven | система сборки и управления зависимостями |
| Language | Java | язык курса |
| Spring Boot | 4.1.0 | последняя стабильная (не SNAPSHOT / M) |
| Group | kz.iitu | обратное доменное имя организации |
| Artifact / Name | spring-lab-01 | имя проекта и JAR-файла |
| Package name | kz.iitu.springlab | корневой пакет — от него идёт сканирование компонентов |
| Packaging | Jar | исполняемый архив со встроенным Tomcat |
| Java | 25 | LTS-версия платформы |
| Dependencies | Spring Web, Spring Boot DevTools | веб-стек и автоперезапуск при изменении кода |

В Spring Boot 4 зависимость «Spring Web» генерируется как `spring-boot-starter-webmvc` (+ `spring-boot-starter-webmvc-test` для тестов) — это то же самое, что `spring-boot-starter-web` в Boot 3.

## 4. Строки журнала запуска (задание 3)
```
:: Spring Boot ::  (v4.1.0)                                  ← версия Spring Boot
Tomcat initialized with port 8080 (http)                     ← порт встроенного Tomcat
Started SpringLabApplication in 1.8 seconds (process running for 2.1)  ← время старта
```
> Вставить строки из своего запуска (время старта будет своим).

Запуск из терминала: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`), либо `./mvnw clean package` и `java -jar target/spring-lab-01-0.0.1-SNAPSHOT.jar`. Запрос `http://localhost:8080/` → Whitelabel Error Page, статус 404: сервер работает, но обработчика для `/` нет.

## 5. Структура проекта и pom.xml (задание 4)
| Путь | Назначение |
|---|---|
| pom.xml | описание сборки, координаты артефакта, зависимости |
| mvnw, mvnw.cmd, .mvn/ | Maven Wrapper — сборка без установленного Maven |
| src/main/java/ | исходный код приложения |
| src/main/resources/application.properties | настройки приложения |
| src/main/resources/static/ | статические ресурсы: CSS, JS, картинки |
| src/main/resources/templates/ | шаблоны представлений (Thymeleaf) |
| src/test/java/ | автотесты |
| target/ | результат сборки (не попадает в Git) |

- **parent** `spring-boot-starter-parent` — задаёт версии всех управляемых зависимостей (BOM), кодировку, настройки плагинов; поэтому у стартеров не указываются версии.
- **java.version** — версия Java, под которую компилируется код (25).
- **spring-boot-starter-webmvc** — стартер: один артефакт, который транзитивно подтягивает Spring MVC, встроенный Tomcat, Jackson, логирование.
- **spring-boot-maven-plugin** — собирает исполняемый «толстый» JAR и даёт цель `spring-boot:run`.

**Почему появились spring-webmvc, tomcat-embed-core, jackson-databind?** Это транзитивные зависимости: в pom.xml указан только стартер, а он сам зависит от этих библиотек. Maven строит дерево зависимостей и скачивает всё дерево (`./mvnw dependency:tree`).

## 6. Листинги (задание 5)
- `src/main/java/kz/iitu/springlab/web/HelloController.java`
- `src/main/resources/application.properties`

(вставить текстом из репозитория)

## 7. Проверка эндпоинтов (задание 6)
```
curl -i "http://localhost:8080/api/hello?name=IITU"
HTTP/1.1 200
Content-Type: application/json
{"message":"Hello, IITU!","owner":"Myrzabasov Yerasyl, IS-2501","timestamp":"2026-..."}

curl -i http://localhost:8080/api/info
{"owner":"Myrzabasov Yerasyl, IS-2501","javaVersion":"25...","cpuCores":8}
```
- Порт 9090: `server.port=9090` → в журнале `Tomcat started on port 9090 (http)`; затем вернуть 8080.
- `GET /api/none` → **404 Not Found**: ни один `@RequestMapping` не совпал с путём; Spring Boot отдаёт стандартную страницу/JSON ошибки.

> 📷 Скриншоты ответов /api/hello, /api/info, /api/case.

## 8. Индивидуальное задание — вариант 8: `GET /api/case?text=`
Возвращает строку в верхнем регистре, нижнем регистре и в Title Case. Параметр обязателен — без него ответ **400 Bad Request**.

| Вход `text` | upper | lower | title |
|---|---|---|---|
| `hello world` | HELLO WORLD | hello world | Hello World |
| `sPrInG bOoT` | SPRING BOOT | spring boot | Spring Boot |
| `iitu` | IITU | iitu | Iitu |
| (без параметра) | 400 Bad Request | | |

Эти четыре случая проверяются автотестом `HelloControllerTest` (`./mvnw test`).

## 9. Git
```
git log --oneline
lab01: add individual endpoint /api/case (variant 8) and tests
lab01: add REST controller with /api/hello and /api/info
lab01: generated Spring Boot project skeleton
```
Pull request: `lab01 → main` (ссылка на PR).

## 10. Ответы на вопросы защиты
1. `@SpringBootApplication` = `@SpringBootConfiguration` (класс — источник конфигурации), `@EnableAutoConfiguration` (автоконфигурация по classpath), `@ComponentScan` (поиск компонентов в пакете стартового класса и подпакетах).
2. Потому что `@ComponentScan` по умолчанию сканирует только пакет стартового класса и его подпакеты — класс вне их не станет бином (эндпоинт даст 404).
3. Стартер — набор согласованных зависимостей под одну задачу. Библиотеки появились транзитивно.
4. parent задаёт версии зависимостей (BOM) и настройки плагинов.
5. `@RestController` = `@Controller` + `@ResponseBody`: результат метода пишется в тело ответа (JSON), а не трактуется как имя представления.
6. Из `server.port` (по умолчанию 8080). Изменить: в application.properties, аргументом `--server.port=9090`, переменной окружения `SERVER_PORT`.
7. `@Value` внедряет значение свойства; `${app.owner:unknown}` — значение `app.owner`, а если его нет — `unknown`.
8. Для пути `/` нет обработчика и нет `static/index.html` → 404.
9. Через `HttpMessageConverter` с библиотекой Jackson.
10. target/ — генерируемые артефакты сборки; их можно воспроизвести, в репозитории они только мешают.
11. `add` — в индекс (staging), `commit` — снимок в локальной истории, `push` — отправка коммитов на удалённый сервер.
12. `java -jar` — сервер встроен в приложение, не нужен отдельный сервер приложений, одинаковый запуск везде (в т.ч. в Docker).

## 11. Выводы
Настроено окружение, сгенерирован проект Spring Boot 4.1, изучена структура и pom.xml, реализованы эндпоинты `/api/hello`, `/api/info` и индивидуальный `/api/case`, работа опубликована в Git с отдельной веткой и pull request. Основная сложность — понять, откуда берутся транзитивные зависимости и почему контроллер должен лежать в подпакете стартового класса.
