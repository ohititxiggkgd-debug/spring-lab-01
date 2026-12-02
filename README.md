# spring-lab-01

Laboratory works for **RWPSF 3305 — Web Application Development with Spring Framework** (IITU).

Student: **Myrzabasov Yerasyl (Мырзабасов Ерасыл)**, group **IS-2501**. Register number 7 →
variant **8** in labs 1, 2, 3, 12, 13 (`7 mod 12 + 1`) and variant **7** in labs 4, 5, 10.

The course is one end-to-end project; every laboratory work lives in its own branch and is built on top of the previous one:

| Branch | Laboratory work | Variant |
|---|---|---|
| `main` | Generated Spring Boot project skeleton | — |
| `lab01` | First Spring Boot application, REST controller | 8 — `GET /api/case` |
| `lab02` | IoC container, DI, scopes, life cycle | 8 — `html` notifier |
| `lab03` | YAML, profiles, `@ConfigurationProperties`, Actuator | 8 — `app.export` |
| `lab04` | Spring AOP: logging, timing, audit aspects | 7 — rate limiting |
| `lab05` | Spring MVC: controllers, model, view, static resources | 7 — `POST /api/books/bulk` |
| `lab10` | Spring Security, DB users, BCrypt, roles, CSRF (on top of the JPA/Flyway baseline of labs 6–9) | 7 — remember-me |
| `lab12` | Testing: JUnit 5, Mockito, MockMvc, `@DataJpaTest`, Testcontainers, JaCoCo | 8 — `CatalogueService` |
| `lab13` | Caching, `@Async`, `@Scheduled`, virtual threads vs WebFlux | 8 — `ReviewService.forBook` · Redis |
| `lab-transactions` | Spring transactions and schema versioning (separate project in `transactions-lab/`) | — |

Each branch has a report draft in `docs/` (the transactions lab: `transactions-lab/REPORT.md`).

Pull requests (each lab is opened against the previous lab, so the diff shows only that lab):
[lab01 #1](../../pull/1) · [lab02 #2](../../pull/2) · [lab03 #3](../../pull/3) · [lab04 #4](../../pull/4) ·
[lab05 #5](../../pull/5) · [lab10 #6](../../pull/6) · [lab12 #7](../../pull/7) · [lab13 #8](../../pull/8) ·
[transactions #9](../../pull/9)

Local infrastructure for labs 10–13: `docker compose up -d` (PostgreSQL 17 + Redis 7).
Demo users (lab 10): `user / user123`, `admin / admin123` — teaching passwords only.

## Build and run

```bash
./mvnw spring-boot:run          # macOS / Linux
mvnw.cmd spring-boot:run        # Windows
./mvnw clean package && java -jar target/spring-lab-01-0.0.1-SNAPSHOT.jar
```

Requirements: JDK 25 (21 is acceptable), Git. Maven is downloaded by the wrapper.
