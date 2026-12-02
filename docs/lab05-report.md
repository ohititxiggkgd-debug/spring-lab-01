# Лабораторная работа №5 — отчёт (черновик)

**Тема:** Веб-приложение на Spring MVC: контроллеры, маршрутизация, параметры запроса, передача данных в представление, статические ресурсы
**Студент:** Мырзабасов Ерасыл, IS-2501 · **Вариант:** 7 — `POST /api/books/bulk`
**Ветка:** `lab05`

## 1. Цель
Построить веб-слой на Spring MVC: контроллеры обоих видов, отображение URL на методы, чтение всех частей HTTP-запроса, осмысленные коды статуса через `ResponseEntity`, модель для представления, статические ресурсы, Post/Redirect/Get.

## 2. Листинги
`catalog/Book.java`, `catalog/BookRepository.java`, `catalog/BookService.java`, `web/BookRestController.java`, `web/BookPageController.java`, `templates/books/list.html`, `static/css/app.css`, `static/index.html`.

## 3. Пять REST-операций
| Запрос | Статус | Тело |
|---|---|---|
| `GET /api/books` | 200 | массив из 3 книг |
| `GET /api/books?author=Bloch&limit=1` | 200 | `[{"id":1,"title":"Effective Java","author":"Joshua Bloch","year":2018}]` |
| `GET /api/books/1` / `GET /api/books/999` | 200 / 404 | книга / пусто |
| `POST /api/books` (JSON) | 201, `Location: /api/books/4` | созданная книга с id |
| `PUT /api/books/1` / `PUT /api/books/999` | 200 / 404 | заменённая книга / пусто |
| `DELETE /api/books/2` дважды | 204, затем 404 | пусто |

Команды (PowerShell — используйте `curl.exe`):
```
curl -i http://localhost:8080/api/books
curl -i -X POST http://localhost:8080/api/books -H "Content-Type: application/json" -d "{\"title\":\"Pro Spring 6\",\"author\":\"Cosmina\",\"year\":2023}"
curl -i -X DELETE http://localhost:8080/api/books/2
```

## 4. Страница /books
`BookPageController` (`@Controller`) кладёт в `Model` атрибуты `books`, `author`, `title` и возвращает логическое имя `books/list` → Thymeleaf находит `templates/books/list.html`. Фильтр: `/books?author=Bloch`.
`/css/app.css` и `/` работают без контроллера: Spring Boot регистрирует обработчик статических ресурсов для `classpath:/static/`, а `static/index.html` — страница приветствия.
> 📷 Скриншоты /books и /books?author=Bloch.

## 5. Post/Redirect/Get
`POST /books` (форма) → книга создаётся, flash-атрибут `message`, ответ **302 Location: /books** → браузер делает GET → сообщение «Book «Java Precisely» has been added» показывается один раз. F5 повторяет только GET — дубликата нет.
```
curl -i -X POST http://localhost:8080/books -d "title=Java Precisely&author=Sestoft&year=2016"
HTTP/1.1 302
Location: http://localhost:8080/books
```

## 6. Таблица кодов ошибок (4.3)
| Что отправляем | Статус | Почему |
|---|---|---|
| `GET /api/books/abc` | 400 | путь совпал, но `abc` не конвертируется в `long` для `@PathVariable` — метод не вызывается |
| `GET /api/nothing` | 404 | ни один маппинг не совпал с путём (и нет статического ресурса) |
| `DELETE /api/books` (без id) | 405 | путь `/api/books` есть, но для него объявлены только GET и POST |
| `POST /api/books` с `Content-Type: text/plain` | 415 | нет `HttpMessageConverter`, читающего `text/plain` в `Book` (`@RequestBody` ждёт JSON) |
| `GET /api/books` с `Accept: application/xml` | 406 | нет конвертера, умеющего писать XML |

Все пять случаев проверены тестом `BookControllersTest.errorStatuses`.

## 7. Индивидуальное задание — вариант 7: `POST /api/books/bulk`
Принимает массив записей в теле, создаёт каждую и возвращает **201 Created** со списком созданных книг (с id).
```
curl -i -X POST http://localhost:8080/api/books/bulk -H "Content-Type: application/json" ^
  -d "[{\"title\":\"Refactoring\",\"author\":\"Martin Fowler\",\"year\":2018},{\"title\":\"Domain-Driven Design\",\"author\":\"Eric Evans\",\"year\":2003}]"
HTTP/1.1 201
[{"id":4,"title":"Refactoring",...},{"id":5,"title":"Domain-Driven Design",...}]
```
Тест: `bulkCreatesEveryRecordAndReturns201`.

## 8. Ответы на вопросы
1. Браузер → Tomcat → `DispatcherServlet` → `HandlerMapping` находит метод → `HandlerAdapter` связывает аргументы и вызывает → результат: у `@RestController` пишет `HttpMessageConverter` (JSON), у `@Controller` имя представления разрешает `ViewResolver` → ответ.
2. HandlerMapping — «какой метод обработает запрос»; HandlerAdapter — «как его вызвать» (аргументы, возвращаемое значение).
3. `@ResponseBody` — результат пишется в тело ответа, а не трактуется как имя view. Он внутри `@RestController`.
4. `author`, `limit` — query-параметры (`@RequestParam`), `id` — сегмент пути (`@PathVariable`), тело — `@RequestBody`.
5. `?limit=abc` → 400: конвертация типа падает до вызова метода.
6. `required = false` → параметр может отсутствовать (будет `null`); без атрибутов он обязателен, отсутствие → 400.
7. 201 сообщает, что ресурс создан; `Location` — URL нового ресурса.
8. Ресурс уже удалён — удалять нечего → 404.
9. Модель — карта атрибутов; заполняет контроллер, читает шаблон.
10. `ThymeleafViewResolver`: префикс `classpath:/templates/` + имя + суффикс `.html`.

## 9. Выводы
Front controller (`DispatcherServlet`) берёт на себя маршрутизацию, конвертацию параметров и тела, выбор представления и обработку ошибок — разработчик пишет только методы-обработчики и по кодам статуса сразу видит, какая часть маппинга не совпала.
