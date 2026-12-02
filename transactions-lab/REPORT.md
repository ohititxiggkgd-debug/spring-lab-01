# Laboratory work — Spring Transaction Management and Database Schema Versioning

**Student:** Myrzabasov Yerasyl (Мырзабасов Ерасыл), group IS-2501
**Project:** `transactions-lab/` in branch `lab-transactions` · Spring Boot 3.5, Java 17+, Spring Data JPA, **H2** (in-memory), **Flyway** (option A; Liquibase is not used)

Run: `cd transactions-lab` → `mvnw.cmd spring-boot:run` (H2 console at `/h2-console`, JDBC URL `jdbc:h2:mem:txlab`) · tests: `mvnw.cmd test`.
API: `GET /api/accounts`, `POST /api/transfers` `{"fromId":1,"toId":2,"amount":100.00}`.

All observations below were produced by the automated tests in `src/test/java/kz/iitu/txlab` (the log lines are copied from the GitHub Actions run).

## 1. Project structure
| Part | File |
|---|---|
| Entity with `@Version` | `account/Account.java` |
| Repository | `account/AccountRepository.java` (`JpaRepository<Account, Long>`) |
| Service with transfers | `account/TransferService.java` |
| Propagation demo | `audit/AuditService.java`, `audit/PropagationDemoService.java`, `audit/AuditLog.java` |
| REST | `web/AccountController.java` (409 Conflict on an optimistic-lock failure) |
| Migrations | `db/migration/V1__create_accounts.sql`, `V2__add_status.sql`, `V3__create_audit_log.sql`, `V4__index_owner_name.sql` |

`spring.jpa.hibernate.ddl-auto=validate`: Flyway creates the schema, Hibernate only checks the mapping against it.

## 2. Task A — declarative transactions and rollback (`TransferRollbackTest`)
| # | Case | Result |
|---|---|---|
| 1 | transfer 100.00 Alice → Bob | Alice 1000 → **900**, Bob 500 → **600** |
| 2 | transfer 5000.00 (more than Alice has) | `IllegalStateException: Insufficient funds`; Alice **1000**, Bob **500** — nothing changed |
| 3 | unchecked exception after the debit (the debit was even `saveAndFlush`-ed to the DB) | transaction rolled back; Alice **1000**, Bob **500** |
| 4a | **checked** exception (`TransferFailedException`) after the debit, plain `@Transactional` | transaction **committed**: Alice **900**, Bob **500** — half a transfer! |
| 4b | the same with `@Transactional(rollbackFor = TransferFailedException.class)` | rolled back: Alice **1000**, Bob **500** |

Log (case 3):
```
JpaTransactionManager : Creating new transaction with name [...TransferService.transferFailingAfterDebit]: PROPAGATION_REQUIRED,ISOLATION_DEFAULT
Hibernate: update accounts set balance=?,owner_name=?,status=?,version=? where id=? and version=?
JpaTransactionManager : Initiating transaction rollback
JpaTransactionManager : Rolling back JPA transaction on EntityManager [SessionImpl(...)]
```

**Explanation of 4:** by default Spring rolls back only on `RuntimeException` and `Error`. A checked exception is treated as a "business outcome" the caller is expected to handle, so the transaction commits whatever was done before the throw. `rollbackFor` (or `rollbackForClassName`) adds checked exception types to the rollback rule; `noRollbackFor` does the opposite.

## 3. Task B — propagation (`PropagationTest`)
The outer `@Transactional` method makes a transfer, calls the inner audit method, and then throws **after the inner method has returned**.

| Inner propagation | Audit record after the outer rollback | Transfer |
|---|---|---|
| `REQUIRED` | **absent** | rolled back |
| `REQUIRES_NEW` | **present** | rolled back |

```
JpaTransactionManager : Participating in existing transaction                       ← REQUIRED joins the outer one
JpaTransactionManager : Suspending current transaction, creating new transaction with name [kz.iitu.txlab.audit.AuditService.recordInNewTransaction]
JpaTransactionManager : Initiating transaction commit                                ← the inner one commits on its own
JpaTransactionManager : Resuming suspended transaction after completion of inner transaction
JpaTransactionManager : Initiating transaction rollback                              ← the outer one rolls back
```
Why: with `REQUIRED` the audit insert is part of the same physical transaction, so the outer rollback undoes it. `REQUIRES_NEW` suspends the outer transaction, opens a second physical transaction (another connection), and commits it before returning — the later rollback of the outer transaction cannot touch an already committed one. (The inner method lives in a separate bean, `AuditService`, so the call goes through the proxy; a self-call would ignore the propagation setting.)

**Other propagation levels:** `SUPPORTS` — read-only helpers that work with or without a transaction; `MANDATORY` — a repository-level method that must never run outside a business transaction (fails fast); `NOT_SUPPORTED` — a slow call to an external system that must not hold DB locks; `NEVER` — code that must assert there is no transaction (e.g. a method that does remote I/O); `NESTED` — a savepoint inside the outer transaction (JDBC savepoints; not supported by `JpaTransactionManager` with Hibernate by default) — e.g. try one item of a batch and roll back only that item.

## 4. Task C — isolation and concurrent access (`IsolationTest`) — **database: H2 2.x (MVStore, MVCC)**
Transaction R reads Alice's balance, a second transaction W on another thread (its own connection) updates it to 777.00 and **commits**, then R reads again.

| Isolation of R | First read | Second read | Observed |
|---|---|---|---|
| `READ_COMMITTED` | 1000.00 | **777.00** | non-repeatable read happens: R sees W's commit |
| `REPEATABLE_READ` | 1000.00 | **1000.00** | R keeps its snapshot; W's commit (777.00) is visible after R ends |

```
IsolationTest : READ_COMMITTED on H2: first read 1000.00, second read 777.00
IsolationTest : REPEATABLE_READ on H2: first read 1000.00, second read 1000.00
```
Note that on H2 the writer was **not blocked** in either case (MVCC: readers do not lock). Other engines differ: PostgreSQL's `REPEATABLE READ` is also snapshot-based but would make R *fail* with a serialization error if R then tried to update the same row; MySQL/InnoDB's default `REPEATABLE READ` uses a consistent snapshot for plain reads but `SELECT ... FOR UPDATE` reads the latest version; Oracle has no `REPEATABLE READ` at all (only `READ COMMITTED` and `SERIALIZABLE`). The results above therefore describe H2 only.

## 5. Task D — optimistic locking (`OptimisticLockingTest`)
1. Two independent transactions load Alice (both copies have `version = 0`).
2. Copy 1: debit 100 → commit → `UPDATE ... where id=? and version=0` succeeds, the row now has `version = 1`, balance 900.
3. Copy 2 (stale, still `version = 0`): debit 50 → save → the `UPDATE ... where version=0` matches **0 rows** → Hibernate throws `StaleObjectStateException`, Spring translates it into **`ObjectOptimisticLockingFailureException`**.
4. Balance stays **900.00** — not 950.00.

Why the second update must not win silently: it was computed from a value (1000) that is no longer true; applying it would **lose** the first debit of 100 (a lost update — money appears from nowhere). Safe responses: report the conflict to the user (the REST API answers **409 Conflict** "reload it and try again"), refresh the data and let the user decide, or automatically retry the *whole* read-modify-write only when the operation is idempotent/safe to repeat (e.g. "debit 50 from the current balance", re-reading it inside the retry).

## 6. Task E — schema versioning (`FlywayMigrationTest`)
Start on an empty database (H2 in-memory is empty on every start):
```
DbMigrate : Migrating schema "PUBLIC" to version "1 - create accounts"
DbMigrate : Migrating schema "PUBLIC" to version "2 - add status"
DbMigrate : Migrating schema "PUBLIC" to version "3 - create audit log"
DbMigrate : Migrating schema "PUBLIC" to version "4 - index owner name"
DbMigrate : Successfully applied 4 migrations to schema "PUBLIC", now at version v4
```
`flyway_schema_history`:
```
{version=null, description=<< Flyway Schema History table created >>, success=true}
{version=1, description=create accounts,      success=true}
{version=2, description=add status,           success=true}
{version=3, description=create audit log,     success=true}
{version=4, description=index owner name,     success=true}
```
- **Restart:** `flyway.migrate()` run again executes **0** migrations and nothing is pending — applied versions are recorded with their checksums and skipped (on a persistent database the log says `Schema "PUBLIC" is up to date. No migration necessary.`).
- **New migration:** `V4__index_owner_name.sql` (`CREATE INDEX idx_accounts_owner_name ...`) is applied as the next version; the index exists in `information_schema.indexes`.
- **Why an applied migration must not be edited:** Flyway stores a checksum of every applied script. Editing V1 changes the checksum → `validate` fails on the next start ("Migration checksum mismatch"), and, worse, databases that already ran the old V1 would never get the change while new databases would — environments drift apart. Every change is a new version.

## 7. Answers to the report questions
1. **@Transactional** opens a transaction before the method (through a proxy), commits after it, rolls back on a runtime exception. Boundaries belong on the **service layer** — around one business operation (a whole transfer), not on repositories or controllers.
2. **REQUIRED** joins an existing transaction or creates one — one commit/rollback for everything. **REQUIRES_NEW** always suspends the current one and runs in its own physical transaction that commits/rolls back independently.
3. **READ_COMMITTED** prevents dirty reads; **REPEATABLE_READ** additionally prevents non-repeatable reads (and, in snapshot implementations like H2/PostgreSQL, phantoms for plain reads). Yes, behaviour varies by database — see section 4.
4. **@Version**: each UPDATE contains `where version = <read version>` and sets `version = version + 1`; 0 updated rows means someone changed the row in between → optimistic-lock exception.
5. Migrations are part of the code: the schema must be reproducible on every environment from an empty DB, reviewed and versioned together with the entities. Immutable after deployment because other databases have already applied them (checksums, drift).
6. **Flyway** — plain SQL, simple linear versions, the team writes SQL anyway (this lab). **Liquibase** — database-agnostic changelogs (YAML/XML), built-in rollback, preconditions, contexts/labels — when the same changes must run on several different DBMSs or rollbacks must be generated.

## 8. Conclusion
In this laboratory work, I implemented an atomic money transfer with `@Transactional`, an audit log with two propagation modes, optimistic locking with `@Version`, and Flyway migrations V1–V4. I observed that a runtime exception rolls back even an already flushed debit, while a checked exception commits it unless `rollbackFor` is set. The propagation experiment showed that a `REQUIRES_NEW` audit record survives the rollback of the outer transaction, whereas a `REQUIRED` one does not. The isolation test on the H2 database showed that `READ_COMMITTED` sees another transaction's commit on the second read and `REPEATABLE_READ` keeps the first value. Optimistic locking prevented a lost update: the stale copy was rejected and the balance stayed 900, not 950. The migration tool applied V1–V4 once and skipped them on the next run. The main lesson learned was that transaction boundaries, rollback rules and isolation are business decisions that must be tested, not assumed — and that the result depends on the actual database.
