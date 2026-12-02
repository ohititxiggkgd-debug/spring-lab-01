package kz.iitu.txlab.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Task B: the inner methods. A separate bean, so calls from the outer service go through the proxy. */
@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    /** REQUIRED: joins the caller's transaction — it commits or rolls back together with the caller. */
    @Transactional(propagation = Propagation.REQUIRED)
    public void recordInCallerTransaction(String message) {
        repository.save(new AuditLog(message));
    }

    /** REQUIRES_NEW: suspends the caller's transaction and commits its own before returning. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordInNewTransaction(String message) {
        repository.save(new AuditLog(message));
    }
}
