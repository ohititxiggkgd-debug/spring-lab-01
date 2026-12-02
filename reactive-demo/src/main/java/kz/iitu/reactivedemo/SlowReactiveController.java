package kz.iitu.reactivedemo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.Map;

/** Lab 13, task 5: one delay, three implementations. */
@RestController
class SlowReactiveController {

    private final Duration delay;

    SlowReactiveController(@Value("${app.slow.delay:500ms}") Duration delay) {
        this.delay = delay;
    }

    /** Non-blocking: a timer fires after the delay; no thread waits in the meantime. */
    @GetMapping("/slow")
    Mono<Map<String, Object>> slow() {
        return Mono.delay(delay)
                .map(t -> Map.of("ok", true, "thread", Thread.currentThread().getName()));
    }

    /** The mistake: Thread.sleep on an event-loop thread blocks every connection that loop serves. */
    @GetMapping("/blocking")
    Mono<Map<String, Object>> blocking() throws InterruptedException {
        Thread.sleep(delay);
        return Mono.just(Map.of("ok", true, "thread", Thread.currentThread().getName()));
    }

    /** The fix without removing the sleep: move it to boundedElastic, Reactor's pool for blocking calls. */
    @GetMapping("/fixed")
    Mono<Map<String, Object>> fixed() {
        return Mono.fromCallable(() -> {
                    Thread.sleep(delay);
                    return Map.<String, Object>of("ok", true, "thread", Thread.currentThread().getName());
                })
                .subscribeOn(Schedulers.boundedElastic());
    }
}
