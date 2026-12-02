package kz.iitu.txlab;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Task C — two independent transactions on the same row, on H2 2.x (MVStore, MVCC).
 * Transaction R reads Alice's balance, transaction W (another thread) changes it and COMMITS,
 * then R reads again. The result is the observed behaviour of THIS database; PostgreSQL, MySQL
 * and Oracle implement the same levels differently.
 */
class IsolationTest extends AbstractTxTest {

    private static final Logger log = LoggerFactory.getLogger(IsolationTest.class);

    @Autowired PlatformTransactionManager txManager;

    @Test
    void readCommittedSeesTheOtherTransactionsCommit() throws Exception {
        BigDecimal[] reads = readTwiceWithConcurrentCommit(TransactionDefinition.ISOLATION_READ_COMMITTED);
        log.info("READ_COMMITTED on H2: first read {}, second read {}", reads[0], reads[1]);

        assertThat(reads[0]).isEqualByComparingTo("1000.00");
        assertThat(reads[1]).isEqualByComparingTo("777.00");   // non-repeatable read is allowed
    }

    @Test
    void repeatableReadKeepsTheFirstValue() throws Exception {
        BigDecimal[] reads = readTwiceWithConcurrentCommit(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        log.info("REPEATABLE_READ on H2: first read {}, second read {}", reads[0], reads[1]);

        assertThat(reads[0]).isEqualByComparingTo("1000.00");
        assertThat(reads[1]).isEqualByComparingTo("1000.00");  // the snapshot of the first read
        assertThat(balance(alice)).isEqualByComparingTo("777.00"); // but the writer did commit
    }

    private BigDecimal[] readTwiceWithConcurrentCommit(int isolation) throws Exception {
        TransactionTemplate reader = new TransactionTemplate(txManager);
        reader.setIsolationLevel(isolation);
        TransactionTemplate writer = new TransactionTemplate(txManager);

        return reader.execute(status -> {
            BigDecimal first = balance(alice);
            try {
                // the writer runs on ANOTHER thread, so it gets its own connection and transaction
                CompletableFuture.runAsync(() -> writer.executeWithoutResult(s ->
                                jdbc.update("update accounts set balance = 777.00 where id = ?", alice)))
                        .get(10, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException("writer failed", e);
            }
            BigDecimal second = balance(alice);
            return new BigDecimal[] {first, second};
        });
    }
}
