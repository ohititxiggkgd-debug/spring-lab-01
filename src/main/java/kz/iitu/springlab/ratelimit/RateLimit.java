package kz.iitu.springlab.ratelimit;

import java.lang.annotation.*;

/** Individual assignment, variant 7: at most {@code perMinute} calls of the method per minute. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    int perMinute() default 5;
}
