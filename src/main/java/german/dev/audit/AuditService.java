package german.dev.audit;

import german.dev.dao.springdata.AuditEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private static final int MAX_ACCOUNT_NUMBER_LENGTH = 50;

    private final AuditEventRepository auditEventRepository;

    public AuditService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveSuccessEvent(AuditEventType eventType, String entityType, Long entityId,
                                 String accountNumber, String message) {
        saveEvent(eventType, entityType, entityId, accountNumber, message, true);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveFailedEvent(AuditEventType eventType, String entityType, Long entityId,
                                String accountNumber, String message) {
        saveEvent(eventType, entityType, entityId, accountNumber, message, false);
    }

    private void saveEvent(AuditEventType eventType, String entityType, Long entityId,
                           String accountNumber, String message, boolean success) {
        String auditAccountNumber = accountNumber;
        if (accountNumber != null && accountNumber.codePointCount(0, accountNumber.length()) > MAX_ACCOUNT_NUMBER_LENGTH) {
            auditAccountNumber = null;
        }
        var event = new AuditEvent(eventType, entityType, entityId, auditAccountNumber, message,
                success, LocalDateTime.now(ZoneOffset.UTC));
        log.debug("Сохраняем событие аудита {} для {} {}", eventType, entityType, entityId);
        auditEventRepository.save(event);
    }
    @Transactional(readOnly = true)
    public Page<AuditEvent> findAll(Pageable pageable) {
        return auditEventRepository.findAllByOrderByCreatedAtDescIdDesc(pageable);
    }
    @Transactional(readOnly = true)
    public List<AuditEvent> findByAccountNumber(String accountNumber) {
        return auditEventRepository.findByAccountNumberOrderByCreatedAtDescIdDesc(accountNumber);
    }
    @Transactional(readOnly = true)
    public List<AuditEvent> findFailedEvents() {
        return auditEventRepository.findBySuccessFalseOrderByCreatedAtDescIdDesc();
    }
    @Transactional(readOnly = true)
    public Page<AuditEvent> findByEventType(AuditEventType eventType, Pageable pageable) {
        return auditEventRepository.findByEventTypeOrderByCreatedAtDescIdDesc(eventType, pageable);
    }
}
