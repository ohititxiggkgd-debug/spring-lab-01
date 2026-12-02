package kz.iitu.springlab.review;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * Lab 13, variant 8 — the @Async task «new-review notification».
 * The method receives the review IDENTIFIER, not the entity: it runs on another thread,
 * outside the caller's transaction and persistence context.
 */
@Service
public class ReviewNotificationService {

    private static final Logger log = LoggerFactory.getLogger(ReviewNotificationService.class);
    static final Duration MAIL_SERVER_DELAY = Duration.ofSeconds(2);

    @Async
    public CompletableFuture<Void> newReview(long reviewId) {
        log.info("sending new-review notification for review {} on {}", reviewId, Thread.currentThread().getName());
        sleep(MAIL_SERVER_DELAY);   // stands in for a mail server
        log.info("notification for review {} sent", reviewId);
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Broken on purpose (task 2): a call to the @Async method from the same class goes through {@code this},
     * past the proxy, so it runs synchronously on the request thread and the caller waits two seconds.
     */
    public void newReviewViaSelfInvocation(long reviewId) {
        newReview(reviewId);
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
