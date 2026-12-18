package german.dev.listener;

import german.dev.event.AccountStatusChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class AccountStatusLoggingListener {
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void logStatusChange(AccountStatusChangedEvent event) {
        log.info("Статус счёта ID {} изменён с {} на {}",
                event.accountId(), event.previousStatus(), event.newStatus());
    }
}
