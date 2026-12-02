package kz.iitu.springlab.review;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * Lab 13, variant 8 — the @Scheduled job «stale review cleanup», fixedDelay 2 min.
 * fixedDelay (not fixedRate) because it touches the database: the next run starts two minutes
 * after the previous one FINISHED, so runs never overlap.
 */
@Component
public class ReviewCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(ReviewCleanupJob.class);

    private final ReviewRepository reviews;
    private final Duration retention;

    public ReviewCleanupJob(ReviewRepository reviews, @Value("${app.reviews.retention:730d}") Duration retention) {
        this.reviews = reviews;
        this.retention = retention;
    }

    @Scheduled(fixedDelayString = "${app.reviews.cleanup.fixed-delay:PT2M}",
               initialDelayString = "${app.reviews.cleanup.initial-delay:PT1M}")
    @Transactional
    @CacheEvict(cacheNames = "reviews", allEntries = true)
    public int removeStaleReviews() {
        Instant before = Instant.now().minus(retention);
        int removed = reviews.deleteCreatedBefore(before);
        log.info("stale review cleanup: {} review(s) older than {} removed (thread {})",
                removed, before, Thread.currentThread().getName());
        return removed;
    }
}
