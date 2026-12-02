package kz.iitu.txlab.audit;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    boolean existsByMessage(String message);
}
