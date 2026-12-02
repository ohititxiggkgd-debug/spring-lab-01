# Лабораторная работа №2 — отчёт (черновик)

**Тема:** IoC-контейнер: объявление бинов, способы внедрения, области видимости, жизненный цикл, разрешение неоднозначности
**Студент:** Мырзабасов Ерасыл, IS-2501 · **Вариант:** 8 (бин `html`)

## 1. Цель
Освоить контейнер инверсии управления Spring: объявлять бины разными способами, внедрять зависимости через конструктор, управлять областью видимости и жизненным циклом, разрешать неоднозначность при нескольких реализациях интерфейса.

## 2. Структура пакетов
```
kz.iitu.springlab
├── SpringLabApplication
├── config     FormatConfig (@Bean DateTimeFormatter), ContainerReport (CommandLineRunner)
├── lifecycle  LifecycleDemo (@PostConstruct / @PreDestroy)
├── notify     Notifier, ConsoleNotifier, EmailNotifier(@Primary), NoopNotifier(@Fallback),
│              HtmlNotifier (вариант 8), NotificationService
├── scope      Ticket (prototype), TicketOffice (singleton + ObjectProvider)
└── web        HelloController, Lab2Controller
```

## 3. Эксперимент с @Primary (задание 2)
Если закомментировать `@Primary` у `EmailNotifier`, приложение не стартует:
```
***************************
APPLICATION FAILED TO START
***************************
Description:
Parameter 0 of constructor in kz.iitu.springlab.notify.NotificationService required a single bean, but 3 were found:
	- console: defined in file [.../ConsoleNotifier.class]
	- email: defined in file [.../EmailNotifier.class]
	- html: defined in file [.../HtmlNotifier.class]
Action:
Consider marking one of the beans as @Primary, updating the consumer to accept multiple beans, or using @Qualifier ...
```
(в исходной версии без варианта кандидатов два: console и email; `noop` не в списке, т.к. помечен `@Fallback`).
**Почему @Fallback не спасает:** `@Fallback` лишь *исключает* NoopNotifier из числа претендентов. Остаются несколько «обычных» кандидатов (console, email, html), и выбрать один контейнер не может. `@Fallback` помогает только когда обычный кандидат ровно один (или ни одного).

## 4. Ответ /api/lab2/notify?text=IITU
```json
{"primary":"email: IITU","console":"console: IITU",
 "all":["console: IITU","email: IITU","<p>IITU</p>","noop"],
 "beanNames":["console","email","html","noop"]}
```
Порядок в `all` задаётся аннотацией `@Order`: 1 console → 2 email → 3 html → 99 noop (меньше значение — раньше). В `Map` ключи — имена бинов.

## 5. Бин через @Bean (задание 4)
Имя бина — имя метода: `reportDateFormatter`. `Locale` не объявлен бином, потому что это неизменяемое значение-параметр, которое нигде больше не внедряется; создавать бин ради константы бессмысленно.

## 6. Жизненный цикл (задание 5)
```
LIFECYCLE >> 2026-12-02 18:00:01 1. Constructor called
LIFECYCLE >> 2026-12-02 18:00:01 2. @PostConstruct executed
...
Started SpringLabApplication in 1.9 seconds
...  (после Stop в IDE)
LIFECYCLE >> 2026-12-02 18:05:12 3. @PreDestroy executed
```
Строки 1 и 2 появляются **до** `Started SpringLabApplication` — синглтоны создаются при поднятии контекста. `@PreDestroy` вызывается при корректной остановке (закрытие контекста через shutdown hook). При `kill -9` / «убийстве» процесса JVM не выполняет shutdown hook, контекст не закрывается — метод не вызовется.

## 7. Области видимости (задание 6)
| Что сравниваем | Первый запрос | Второй запрос |
|---|---|---|
| injectedDirectly — оба значения | `a1b2c3d4`, `a1b2c3d4` | `a1b2c3d4`, `a1b2c3d4` |
| viaProvider — оба значения | `9f8e7d6c`, `11223344` | `55667788`, `99aabbcc` |
| office | 12345678 | 12345678 |

(подставить свои значения после двух вызовов `/api/lab2/scopes`)

`TicketOffice` — синглтон, создаётся один раз, и prototype-бин `Ticket`, внедрённый в конструктор, тоже создаётся один раз — поэтому `injectedDirectly` не меняется. `ObjectProvider.getObject()` при каждом вызове просит контейнер создать новый prototype — поэтому `viaProvider` всегда разные.

## 8. Отчёт о контейнере (задание 7)
```
Bean definitions in total: 2xx
Notifier implementations: [console, email, html, noop]
Type of the notificationService bean: kz.iitu.springlab.notify.NotificationService
```

## 9. Индивидуальное задание — вариант 8 `html`
`HtmlNotifier`: `@Component("html")`, `@Order(3)`, `@PostConstruct` пишет строку об инициализации; `send` экранирует `&`, `<`, `>` и оборачивает в `<p>…</p>`. Эндпоинт `GET /api/lab2/custom?text=...` вызывает именно его через `@Qualifier("html")`.

| Вход | Результат |
|---|---|
| `Hello IITU` | `<p>Hello IITU</p>` |
| `<script>alert(1)</script>` | `<p>&lt;script&gt;alert(1)&lt;/script&gt;</p>` |
| `a < b && b > c` | `<p>a &lt; b &amp;&amp; b &gt; c</p>` |

Проверено тестом `Lab2ContainerTest`.

## 10. Ответы на вопросы защиты
1. Бин — объект, созданием и жизнью которого управляет контейнер. Способы: стереотипные аннотации (`@Component`, `@Service`…) + сканирование; `@Bean`-метод в `@Configuration`.
2. Конструктор: поля `final`; объект всегда полностью собран; легко создать в тесте через `new`; зависимости явно видны; циклические зависимости обнаруживаются сразу.
3. Если конструктор один — `@Autowired` не нужен; обязателен, если конструкторов несколько и нужно указать, какой использовать.
4. `NoUniqueBeanDefinitionException`; решения: `@Qualifier`, `@Primary`, `@Fallback` (или `List`/`Map` всех кандидатов).
5. `@Primary` — «выбери меня по умолчанию», `@Fallback` — «выбирай меня, только если больше некого». В задании 2 после снятия `@Primary` осталось несколько обычных кандидатов.
6. `@Order` / интерфейс `Ordered`; без них — порядок регистрации.
7. Все бины типа `Notifier`, ключ — имя бина.
8. Классы сторонних библиотек (JDK, чужие jar) — для них `@Bean`-метод.
9. Имя метода (`reportDateFormatter`).
10. Конструктор → внедрение → `@PostConstruct` → … → `@PreDestroy`. В конструкторе доступны только его параметры; поля, внедряемые позже, и прокси — ещё нет.
11. Нет корректного закрытия контекста — shutdown hook не выполняется.
12. Singleton — один экземпляр на контекст, prototype — новый на каждый запрос к контейнеру. `injectedDirectly` получен один раз при создании синглтона.
13. `ObjectProvider<T>` (или `@Lookup`-метод).
14. Синглтон используется всеми потоками одновременно, изменяемое состояние → гонки. `LifecycleDemo` хранит список событий, но пишет его только при старте/остановке и использует потокобезопасный `CopyOnWriteArrayList`, отдаёт копию — нарушение минимальное.
15. Общее число определений бинов, включая инфраструктурные бины Spring Boot и автоконфигурации — поэтому их сотни.

## 11. Git
`git log --oneline` + ссылка на PR `lab02`.

## 12. Выводы
Изучены способы объявления бинов, внедрение через конструктор, разрешение неоднозначности (`@Qualifier`, `@Primary`, `@Fallback`), коллекции бинов и их порядок, жизненный цикл и области видимости. Главная ловушка — prototype, внедрённый в синглтон, создаётся один раз; решается через `ObjectProvider`.
