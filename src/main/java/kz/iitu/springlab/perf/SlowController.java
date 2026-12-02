package kz.iitu.springlab.perf;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;

/**
 * Lab 13, task 4: an endpoint that does nothing but wait (variant 8: 500 ms), so the measurement
 * isolates the effect of the threading model. The response echoes the thread that served it.
 * It is reachable without a login only in the «perf» profile (app.security.permit-slow).
 */
@RestController
class SlowController {

    private final Duration delay;

    SlowController(@Value("${app.slow.delay:500ms}") Duration delay) {
        this.delay = delay;
    }

    @GetMapping("/api/slow")
    Map<String, Object> slow() throws InterruptedException {
        Thread.sleep(delay);
        return Map.of("ok", true, "thread", Thread.currentThread().toString());
    }
}
