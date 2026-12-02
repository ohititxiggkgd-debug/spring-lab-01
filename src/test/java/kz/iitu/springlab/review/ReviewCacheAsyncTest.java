package kz.iitu.springlab.review;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Lab 13, variant 8: the Redis review cache, its eviction, the @Async notification and the cleanup job. */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class ReviewCacheAsyncTest {

    @Autowired ReviewService reviews;
    @Autowired ReviewNotificationService notifications;
    @Autowired ReviewCleanupJob cleanup;
    @Autowired CacheManager cacheManager;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired org.springframework.data.redis.core.StringRedisTemplate redis;

    long bookId;
    Cache cache;

    @BeforeEach
    void setUp() {
        bookId = jdbc.queryForObject("select id from book where title = 'Dune'", Long.class);
        cache = cacheManager.getCache("reviews");
        cache.clear();
    }

    @Test
    void theCacheIsRedis() {
        assertThat(cacheManager).isInstanceOf(RedisCacheManager.class);
    }

    @Test
    void secondReadComesFromTheCacheAndAWriteEvictsIt() {
        assertThat(cache.get(bookId)).isNull();

        List<ReviewDto> first = reviews.forBook(bookId);        // miss: SQL, then stored in Redis
        assertThat(redis.keys("reviews::*")).as("keys in Redis; proxy %s; cache %s", reviews.getClass(), cache.getClass())
                .contains("reviews::" + bookId);
        assertThat(cache.get(bookId)).isNotNull();
        List<ReviewDto> second = reviews.forBook(bookId);       // hit: no SQL
        assertThat(second).isEqualTo(first);

        ReviewDto added = reviews.add(bookId, "tester", new ReviewRequest(3, "evicts the entry"));
        assertEvicted();                                         // the write path evicted the entry

        assertThat(reviews.forBook(bookId)).extracting(ReviewDto::id).contains(added.id());

        reviews.delete(added.id());
        assertEvicted();                                         // so did the delete
    }

    /**
     * Cache.evict() may be performed asynchronously ("subsequent lookups possibly still seeing the entry",
     * see its Javadoc) — with Redis the DEL can land a moment after the method returned, so the test waits
     * for it (at most two seconds) instead of asserting on the very next instant.
     */
    private void assertEvicted() {
        await().atMost(Duration.ofSeconds(2)).untilAsserted(() -> assertThat(cache.get(bookId)).isNull());
    }

    @Test
    void asyncMethodRunsOnTheAsyncPool(CapturedOutput output) throws Exception {
        notifications.newReview(42L).get(5, TimeUnit.SECONDS);
        assertThat(output.getOut()).contains("review 42 on async-");
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void addingAReviewDoesNotWaitForTheNotification() throws Exception {
        long started = System.nanoTime();
        mvc.perform(post("/api/books/" + bookId + "/reviews").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":5,\"text\":\"async\"}"))
                .andExpect(status().isCreated());
        long asyncMs = (System.nanoTime() - started) / 1_000_000;

        started = System.nanoTime();
        mvc.perform(post("/api/books/" + bookId + "/reviews").param("selfInvocation", "true").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":4,\"text\":\"self-invocation\"}"))
                .andExpect(status().isCreated());
        long selfInvocationMs = (System.nanoTime() - started) / 1_000_000;

        assertThat(asyncMs).isLessThan(ReviewNotificationService.MAIL_SERVER_DELAY.toMillis());
        assertThat(selfInvocationMs).isGreaterThanOrEqualTo(ReviewNotificationService.MAIL_SERVER_DELAY.toMillis());
    }

    @Test
    void cleanupRemovesOnlyStaleReviews() {
        jdbc.update("insert into review (book_id, reader, rating, text, created_at) values (?, 'old', 2, 'stale', now() - interval '3 years')", bookId);

        int removed = cleanup.removeStaleReviews();

        assertThat(removed).isGreaterThanOrEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from review where reader = 'old'", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from review where book_id = ?", Integer.class, bookId)).isPositive();
    }
}
