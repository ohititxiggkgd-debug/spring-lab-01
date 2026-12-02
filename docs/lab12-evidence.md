# Lab 12 — evidence (Мырзабасов Ерасыл, IS-2501, variant 8)

All numbers below come from the GitHub Actions run of `./mvnw -B verify` on branch `lab12`
(Ubuntu runner, JDK 25 Temurin, Docker available). Re-run locally with `mvnw.cmd clean verify`
and open `target/site/jacoco/index.html`.

## `./mvnw clean verify` — summary line

```
[INFO] Tests run: 54, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Testcontainers in the log (task 4 — the container really starts):

```
INFO org.testcontainers.DockerClientFactory -- Testcontainers version: 2.0.5
INFO tc.postgres:17-alpine -- Creating container for image: postgres:17-alpine
INFO tc.postgres:17-alpine -- Container postgres:17-alpine is starting: 2ba48f284aae...
```

## Coverage of the variant package `kz.iitu.springlab.catalog` (from `jacoco.csv`)

| | Lines | Branches | `CatalogueService` branches |
|---|---|---|---|
| Before the extra test (commit `7055b3c`) | 64 / 74 = **86.5 %** | 12 / 16 = **75.0 %** | 5 / 6 |
| After the extra test (commit `17d0653`) | 64 / 74 = **86.5 %** | 13 / 16 = **81.3 %** | **6 / 6** |

## The yellow line that turned green

`CatalogueService.search`:

```java
String fragment = query == null ? "" : query.trim();   // was YELLOW: "1 of 2 branches missed"
```

All four first unit tests passed a non-null query, so only one side of the condition ever ran —
the line count did not change (the line *was* executed), only the branch count shows it.
The test added to take the other way through:

```java
@Test
void nullQueryIsTreatedAsAnEmptyFragment() {
    given(repository.findByTitleContainingIgnoreCaseAndAvailableTrue(eq(""), any(Pageable.class)))
            .willReturn(page(new Book("Sapiens", "Yuval Harari", Genre.HISTORY, 2011)));
    assertThat(service.search(null, null, 0, 10)).extracting(BookDto::title).containsExactly("Sapiens");
}
```

After it, the line is green and `CatalogueService` has 6 / 6 branches covered.

## A branch that is still uncovered

`Book(String title, String author, Genre genre, int year)`: `genre != null ? genre : Genre.OTHER` — the
`null` side never runs in the tests. It **should be tested**, not deleted: `genre` is optional in
`BookRequest` (the lab 5 bulk endpoint and the HTML form may omit it), so the default is real behaviour
that a client relies on, and a regression there would put `null` into a `not null` column.

## Docker

Docker was available on the runner, so no fallback was needed. `H2` is not used anywhere: the
`@DataJpaTest` and the integration test both run against `postgres:17-alpine`.
