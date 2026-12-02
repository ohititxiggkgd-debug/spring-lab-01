# Lab 13 — evidence (Мырзабасов Ерасыл, IS-2501, variant 8)

**Where the numbers come from:** workflow `lab13-loadtest` on GitHub Actions (run 46890587571, commit `5e5479f`),
`ubuntu-latest` runner, **4 vCPU** (`nproc` = 4), JDK 25, load generator **hey** — the same tool and the same
command for every row. PostgreSQL and Redis ran as service containers on the same runner.
Every measurement was preceded by a discarded warm-up (`hey -n 500 -c 50`), then
`hey -n 2000 -c 200 -t 60 <url>` (variant 8: delay **500 ms**, Tomcat pool **20**, concurrency **200**).
The `/blocking` row used `-n 400` (at ≈7 req/s, 2000 requests would take almost five minutes) — same concurrency.
To reproduce on your own machine: `scripts/loadtest.sh http://localhost:8080/api/slow 2000`.

## Ceiling computed BEFORE the run (Little's law)

throughput = concurrency in service / time in service = **20 threads / 0.5 s = 40 req/s**.
With 200 clients and 40 req/s, each request waits in the queue ≈ 200 / 40 = **5 s** (+0.5 s of service).

## Results

| Configuration | Concurrency | req/s | p50, ms | p99, ms | Errors | Thread of one response |
|---|---|---|---|---|---|---|
| MVC, platform threads (pool of 20) | 200 | **39.9** | 5016 | 6025 | 0 | `http-nio-8080-exec-20` |
| MVC, virtual threads | 200 | **389.9** | 501 | 596 | 0 | `VirtualThread[#2306,tomcat-handler-2248]/runnable@ForkJoinPool-1-worker-2` |
| WebFlux, `Mono.delay` | 200 | **391.5** | 501 | 564 | 0 | `parallel-3` |
| WebFlux, `Thread.sleep` on the event loop | 200 | **7.3** | 2003 | 52 086 | 0 | `reactor-http-epoll-1` |
| WebFlux, sleep on `boundedElastic` | 200 | **78.4** | 2501 | 3006 | 0 | `boundedElastic-29` |

## Explanation (Little's law: L = λ · W)

1. **Platform threads:** 39.9 req/s against a computed ceiling of 40 — 99.6 % of it. Twenty threads each hold a
   request for 500 ms, so λ = 20 / 0.5. The other 180 connections wait in Tomcat's accept queue, which is exactly
   why p50 is ≈ 5 s: W = L / λ = 200 / 40 = 5 s. The tiny shortfall is the overhead of JSON, the filter chain and scheduling.
2. **Virtual threads:** the same JVM, the same 500 ms sleep, only `spring.threads.virtual.enabled=true` changed — and
   throughput is ≈ 10× higher. A sleeping virtual thread unmounts from its carrier, so the limit is no longer
   20 threads but the 200 clients themselves: λ = 200 / 0.5 = 400 req/s; we measured 389.9 and p50 ≈ the delay itself.
3. **WebFlux `Mono.delay`:** the same ≈ 390 req/s with a handful of threads: nothing waits on a thread at all, a timer
   completes the response. For pure waiting, virtual threads and reactive code reach the same ceiling — the client's 200.
4. **Blocking on the event loop:** Reactor Netty has one event-loop thread per core — 4 here — so λ = 4 / 0.5 = 8 req/s;
   we measured 7.3. **Surprise:** p50 was "only" 2 s but p99 was 52 s. Connections are pinned to an event loop when they
   are accepted, and the loops did not get equal shares, so some clients were served quickly while others queued behind
   one overloaded loop for almost a minute — the average (13.7 s) hides that unfairness, percentiles show it.
5. **boundedElastic fix:** the sleep moved to Reactor's pool for blocking work, which is capped at 10 × cores = 40 threads:
   λ = 40 / 0.5 = 80 req/s; measured 78.4 and p50 ≈ 200 / 80 = 2.5 s. It recovers only part of the throughput because a
   blocking call still occupies a thread for 500 ms — we only moved it from 4 threads to 40, we did not make it cheap.

**Choice for the catalogue:** Spring MVC + virtual threads — the same throughput as WebFlux for waiting-bound work,
while keeping blocking JPA/JDBC, Spring Security for servlets and Thymeleaf unchanged.

## Cache, @Async and @Scheduled — what the automated tests prove (`ReviewCacheAsyncTest`)

- the cache manager is a `RedisCacheManager`; after the first `forBook(id)` the key `reviews::<id>` exists in Redis;
  the second call returns the same list; `add` and `delete` remove the key;
- `newReview(42)` logs `... review 42 on async-1` — the async pool's thread;
- `POST /api/books/{id}/reviews` returns in less than the 2 s "mail server" delay; with `?selfInvocation=true`
  the same request takes ≥ 2 s (self-invocation bypasses the proxy);
- `removeStaleReviews()` deletes a review dated three years back and keeps the fresh ones.

One observation from CI worth noting: right after `add(...)` a lookup occasionally still saw the old entry for a few
milliseconds. `Cache.evict` is allowed to be asynchronous («subsequent lookups possibly still seeing the entry» —
Spring Javadoc), so the test waits up to 2 s for the eviction instead of checking the very next instant.
