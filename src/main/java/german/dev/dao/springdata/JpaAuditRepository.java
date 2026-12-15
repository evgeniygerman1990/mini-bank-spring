package german.dev.dao.springdata;

import german.dev.audit.AuditEvent;
import german.dev.audit.AuditEventType;
import german.dev.config.PersistenceModes;
import german.dev.repository.AuditRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@Transactional(readOnly = true)
@Profile(PersistenceModes.HIBERNATE)
@RequiredArgsConstructor
public class JpaAuditRepository implements AuditRepository {

    private final AuditEventRepository auditEventRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void save(AuditEvent event) {
        auditEventRepository.save(event);
    }

    @Override
    public Page<AuditEvent> findAll(Pageable pageable) {
        return auditEventRepository.findAllByOrderByCreatedAtDescIdDesc(pageable);
    }

    @Override
    public List<AuditEvent> findByAccountNumber(String accountNumber) {
        return auditEventRepository.findByAccountNumberOrderByCreatedAtDescIdDesc(accountNumber);
    }

    @Override
    public List<AuditEvent> findFailedEvents() {
        return auditEventRepository.findBySuccessFalseOrderByCreatedAtDescIdDesc();
    }

    @Override
    public Page<AuditEvent> findByEventType(AuditEventType eventType, Pageable pageable) {
        return auditEventRepository.findByEventTypeOrderByCreatedAtDescIdDesc(eventType, pageable);
    }
}
