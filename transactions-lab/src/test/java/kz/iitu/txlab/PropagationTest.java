package kz.iitu.txlab;

import kz.iitu.txlab.audit.AuditLogRepository;
import kz.iitu.txlab.audit.PropagationDemoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Task B — REQUIRED versus REQUIRES_NEW when the outer transaction fails after the inner method returned. */
class PropagationTest extends AbstractTxTest {

    @Autowired PropagationDemoService demo;
    @Autowired AuditLogRepository auditLog;

    @Test
    void requiredAuditIsRolledBackWithTheOuterTransaction() {
        assertThatThrownBy(() -> demo.outerFailsAfterRequiredAudit("audit REQUIRED", alice, bob))
                .isInstanceOf(IllegalStateException.class);

        assertThat(auditLog.existsByMessage("audit REQUIRED")).isFalse();   // gone with the outer transaction
        assertThat(balance(alice)).isEqualByComparingTo("1000.00");          // the transfer is gone too
    }

    @Test
    void requiresNewAuditSurvivesTheOuterRollback() {
        assertThatThrownBy(() -> demo.outerFailsAfterRequiresNewAudit("audit REQUIRES_NEW", alice, bob))
                .isInstanceOf(IllegalStateException.class);

        assertThat(auditLog.existsByMessage("audit REQUIRES_NEW")).isTrue(); // committed in its own transaction
        assertThat(balance(alice)).isEqualByComparingTo("1000.00");          // while the outer work rolled back
    }
}
