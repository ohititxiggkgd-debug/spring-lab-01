package kz.iitu.springlab.service;

import kz.iitu.springlab.audit.Audited;
import kz.iitu.springlab.ratelimit.RateLimit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.IntStream;

@Service
public class CatalogService {

    /**
     * Fix for self-invocation (task 4.5): a reference to our own PROXY.
     * Calls through {@code self} go through the proxy, so the aspects fire.
     * {@code @Lazy} injects a lazy-resolution proxy and avoids a circular-reference error.
     */
    @Autowired
    @Lazy
    private CatalogService self;

    @RateLimit(perMinute = 5)   // individual assignment, variant 7
    public String findById(long id) {
        sleep(50);              // simulating a database call
        return "Item no. " + id;
    }

    @Audited(action = "CATALOG_LIST", logArguments = true)
    public List<String> findAll(int limit) {
        sleep(300);             // a deliberately «slow» method
        return IntStream.rangeClosed(1, limit)
                .mapToObj(i -> "Item no. " + i)
                .toList();
    }

    @Audited(action = "CATALOG_REMOVE")
    public String remove(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid identifier: " + id);
        }
        return "Removed item no. " + id;
    }

    /** Self-invocation: both calls go via {@code this}, past the proxy — no advice for remove(). */
    public String removeTwice(long id) {
        String first = remove(id);
        String second = remove(id + 1);
        return first + "; " + second;
    }

    /** The fixed version: the calls go through the proxy reference, so remove() is audited twice. */
    public String removeTwiceFixed(long id) {
        String first = self.remove(id);
        String second = self.remove(id + 1);
        return first + "; " + second;
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
