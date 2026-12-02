package kz.iitu.txlab.audit;

import kz.iitu.txlab.account.TransferService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/** Task B: an outer transaction writes an audit record, then fails after the inner method has returned. */
@Service
public class PropagationDemoService {

    private final AuditService audit;
    private final TransferService transfers;

    public PropagationDemoService(AuditService audit, TransferService transfers) {
        this.audit = audit;
        this.transfers = transfers;
    }

    @Transactional
    public void outerFailsAfterRequiredAudit(String message, Long fromId, Long toId) {
        transfers.transfer(fromId, toId, new BigDecimal("10.00"));
        audit.recordInCallerTransaction(message);
        throw new IllegalStateException("outer transaction fails after the audit record was written");
    }

    @Transactional
    public void outerFailsAfterRequiresNewAudit(String message, Long fromId, Long toId) {
        transfers.transfer(fromId, toId, new BigDecimal("10.00"));
        audit.recordInNewTransaction(message);
        throw new IllegalStateException("outer transaction fails after the audit record was written");
    }
}
