package kz.iitu.springlab.aspect;

import kz.iitu.springlab.ratelimit.RateLimit;
import kz.iitu.springlab.ratelimit.RateLimitExceededException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Individual assignment, variant 7 — rate limiting.
 * A sliding one-minute window per method: the timestamps of the accepted calls are kept in a deque;
 * a call is refused with {@link RateLimitExceededException} when the window is already full.
 * Order 0: the limit is checked before audit, logging and timing, so a refused call costs nothing.
 */
@Aspect
@Component
@Order(0)
public class RateLimitAspect {

    private static final Logger log = LoggerFactory.getLogger(RateLimitAspect.class);
    private static final long WINDOW_NANOS = 60_000_000_000L;

    private final Map<String, Deque<Long>> calls = new ConcurrentHashMap<>();

    @Around("@annotation(rateLimit)")
    public Object limit(ProceedingJoinPoint pjp, RateLimit rateLimit) throws Throwable {
        String method = pjp.getSignature().toShortString();
        Deque<Long> window = calls.computeIfAbsent(method, k -> new ArrayDeque<>());
        long now = System.nanoTime();
        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() >= WINDOW_NANOS) {
                window.pollFirst();                         // forget calls older than a minute
            }
            if (window.size() >= rateLimit.perMinute()) {
                log.warn("[RATE] {} refused: {} calls in the last minute", method, window.size());
                throw new RateLimitExceededException(method, rateLimit.perMinute());
            }
            window.addLast(now);
            log.info("[RATE] {} call {}/{} in the current minute", method, window.size(), rateLimit.perMinute());
        }
        return pjp.proceed();
    }

    /** Remaining calls per method — exposed for the demonstration. */
    public Map<String, Integer> usage() {
        Map<String, Integer> result = new ConcurrentHashMap<>();
        calls.forEach((method, window) -> {
            synchronized (window) {
                result.put(method, window.size());
            }
        });
        return result;
    }

    /** Clears all windows (used by tests). */
    public void reset() {
        calls.clear();
    }
}
