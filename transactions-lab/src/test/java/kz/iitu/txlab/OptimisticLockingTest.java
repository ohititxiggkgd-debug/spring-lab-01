package kz.iitu.txlab;

import kz.iitu.txlab.account.Account;
import kz.iitu.txlab.account.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Task D — two persistence contexts load the same account; the stale one must not overwrite the first update. */
class OptimisticLockingTest extends AbstractTxTest {

    @Autowired AccountRepository repository;
    @Autowired PlatformTransactionManager txManager;

    @Test
    void staleCopyIsRejectedInsteadOfOverwriting() {
        TransactionTemplate tx = new TransactionTemplate(txManager);

        // 1. two independent transactions load the same row (same version)
        Account first = tx.execute(s -> repository.findById(alice).orElseThrow());
        Account second = tx.execute(s -> repository.findById(alice).orElseThrow());
        assertThat(first.getVersion()).isEqualTo(second.getVersion());
        long versionBefore = first.getVersion();

        // 2. the first copy is updated and committed: version + 1
        first.debit(new BigDecimal("100.00"));
        tx.executeWithoutResult(s -> repository.save(first));
        assertThat(jdbc.queryForObject("select version from accounts where id = ?", Long.class, alice))
                .isEqualTo(versionBefore + 1);

        // 3. the stale second copy still carries the old version → UPDATE ... WHERE version = old matches 0 rows
        second.debit(new BigDecimal("50.00"));
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> repository.save(second)))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);

        // 4. the first update survived; the lost update (1000 - 50 = 950) did not happen
        assertThat(balance(alice)).isEqualByComparingTo("900.00");
    }
}
