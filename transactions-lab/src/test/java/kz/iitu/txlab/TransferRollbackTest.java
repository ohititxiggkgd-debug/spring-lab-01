package kz.iitu.txlab;

import kz.iitu.txlab.account.TransferFailedException;
import kz.iitu.txlab.account.TransferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Task A — declarative transactions and rollback. */
class TransferRollbackTest extends AbstractTxTest {

    @Autowired TransferService service;

    @Test
    void successfulTransferMovesTheMoney() {
        service.transfer(alice, bob, new BigDecimal("100.00"));

        assertThat(balance(alice)).isEqualByComparingTo("900.00");
        assertThat(balance(bob)).isEqualByComparingTo("600.00");
    }

    @Test
    void insufficientFundsChangesNeitherBalance() {
        assertThatThrownBy(() -> service.transfer(alice, bob, new BigDecimal("5000.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Insufficient funds");

        assertThat(balance(alice)).isEqualByComparingTo("1000.00");
        assertThat(balance(bob)).isEqualByComparingTo("500.00");
    }

    @Test
    void uncheckedExceptionAfterTheDebitRollsTheDebitBack() {
        assertThatThrownBy(() -> service.transferFailingAfterDebit(alice, bob, new BigDecimal("100.00")))
                .isInstanceOf(IllegalStateException.class);

        // the UPDATE of Alice had been flushed to the database — and was rolled back
        assertThat(balance(alice)).isEqualByComparingTo("1000.00");
        assertThat(balance(bob)).isEqualByComparingTo("500.00");
    }

    @Test
    void checkedExceptionCommitsByDefault() {
        assertThatThrownBy(() -> service.transferFailingWithCheckedException(alice, bob, new BigDecimal("100.00")))
                .isInstanceOf(TransferFailedException.class);

        // default rule: no rollback for checked exceptions → half a transfer was committed
        assertThat(balance(alice)).isEqualByComparingTo("900.00");
        assertThat(balance(bob)).isEqualByComparingTo("500.00");
    }

    @Test
    void rollbackForMakesTheCheckedExceptionRollBack() {
        assertThatThrownBy(() -> service.transferFailingWithCheckedExceptionAndRollbackFor(alice, bob,
                new BigDecimal("100.00")))
                .isInstanceOf(TransferFailedException.class);

        assertThat(balance(alice)).isEqualByComparingTo("1000.00");
        assertThat(balance(bob)).isEqualByComparingTo("500.00");
    }
}
