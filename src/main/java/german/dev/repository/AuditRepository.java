package german.dev.repository;

import german.dev.audit.AuditEvent;
import german.dev.audit.AuditEventType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface AuditRepository {

    void save(AuditEvent event);

    Page<AuditEvent> findAll(Pageable pageable);

    List<AuditEvent> findByAccountNumber(String accountNumber);

    List<AuditEvent> findFailedEvents();

    Page<AuditEvent> findByEventType(
            AuditEventType eventType, Pageable pageable);
}