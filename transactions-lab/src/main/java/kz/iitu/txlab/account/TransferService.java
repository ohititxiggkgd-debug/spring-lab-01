package kz.iitu.txlab.account;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class TransferService {

    private final AccountRepository repository;

    public TransferService(AccountRepository repository) {
        this.repository = repository;
    }

    /** Task A: debit and credit are one atomic unit — both happen or neither does. */
    @Transactional
    public void transfer(Long fromId, Long toId, BigDecimal amount) {
        Account from = repository.findById(fromId).orElseThrow();
        Account to = repository.findById(toId).orElseThrow();
        from.debit(amount);
        to.credit(amount);
        repository.save(from);
        repository.save(to);
    }

    /** Task A.3: an unchecked exception after the debit and before the credit → the whole transaction rolls back. */
    @Transactional
    public void transferFailingAfterDebit(Long fromId, Long toId, BigDecimal amount) {
        Account from = repository.findById(fromId).orElseThrow();
        Account to = repository.findById(toId).orElseThrow();
        from.debit(amount);
        repository.saveAndFlush(from);                       // the UPDATE has really been sent to the database
        throw new IllegalStateException("Simulated failure between debit and credit of account " + to.getId());
    }

    /**
     * Task A.4: a CHECKED exception. Default rule: rollback only for RuntimeException and Error,
     * so this transaction COMMITS — the debit stays, the credit never happened.
     */
    @Transactional
    public void transferFailingWithCheckedException(Long fromId, Long toId, BigDecimal amount)
            throws TransferFailedException {
        Account from = repository.findById(fromId).orElseThrow();
        from.debit(amount);
        repository.save(from);
        throw new TransferFailedException("Checked failure after debit; credit to " + toId + " skipped");
    }

    /** Task A.4: the same, but rollbackFor makes the checked exception roll back too. */
    @Transactional(rollbackFor = TransferFailedException.class)
    public void transferFailingWithCheckedExceptionAndRollbackFor(Long fromId, Long toId, BigDecimal amount)
            throws TransferFailedException {
        Account from = repository.findById(fromId).orElseThrow();
        from.debit(amount);
        repository.save(from);
        throw new TransferFailedException("Checked failure after debit; credit to " + toId + " skipped");
    }
}
