package german.dev.listener;

import german.dev.audit.AuditEventType;
import german.dev.audit.AuditService;
import german.dev.event.TransferFailedEvent;
import german.dev.event.TransferSucceededEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@ConditionalOnProperty(prefix = "bank.audit", name = "enabled", havingValue = "true")
public class TransferEventListener {

    private static final Logger log = LoggerFactory.getLogger(TransferEventListener.class);

    private final AuditService auditService;

    public TransferEventListener(AuditService auditService) {
        this.auditService = auditService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleTransferSuccess(TransferSucceededEvent event) {
        String message = "Перевод со счёта ID %d на счёт ID %d на сумму %s"
                .formatted(event.fromAccountId(), event.toAccountId(), event.amount().toPlainString());
        try {
            auditService.saveSuccessEvent(AuditEventType.TRANSFER_SUCCESS, "TRANSFER",
                    event.transferId(), event.fromAccountNumber(), message);
            log.info("Аудит перевода {} сохранён", event.transferId());
        } catch (RuntimeException exception) {
            log.error("Не удалось сохранить аудит перевода {}", event.transferId(), exception);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
    public void handleTransferFailure(TransferFailedEvent event) {
        try {
            auditService.saveFailedEvent(AuditEventType.TRANSFER_FAILED, "TRANSFER",
                    null, event.fromAccountNumber(), event.reason());
            log.info("Аудит отказа в переводе сохранён");
        } catch (RuntimeException exception) {
            log.error("Не удалось сохранить аудит отказа в переводе", exception);
        }
    }
}
