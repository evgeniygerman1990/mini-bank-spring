package german.dev.listener;

import german.dev.audit.AuditEventType;
import german.dev.audit.AuditService;
import german.dev.event.AccountStatusChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "bank.audit", name = "enabled", havingValue = "true")
public class AccountEventListener {

    private final AuditService auditService;

    public AccountEventListener(AuditService auditService) {
        this.auditService = auditService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleAccountStatusChanged(AccountStatusChangedEvent event) {
        String message = "Статус счёта изменён с %s на %s".formatted(event.previousStatus(), event.newStatus());
        try {
            auditService.saveSuccessEvent(AuditEventType.ACCOUNT_STATUS_CHANGED, "ACCOUNT",
                    event.accountId(), event.accountNumber(), message);
            log.info("Аудит смены статуса счёта {} сохранён", event.accountId());
        } catch (RuntimeException exception) {
            log.error("Не удалось сохранить аудит смены статуса счёта {}", event.accountId(), exception);
        }
    }
}
