package kz.iitu.springlab.ratelimit;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)   // 429 when it reaches a controller
public class RateLimitExceededException extends RuntimeException {

    public RateLimitExceededException(String method, int perMinute) {
        super("Rate limit exceeded for " + method + ": at most " + perMinute + " calls per minute");
    }
}
