package german.dev.listener;

import german.dev.event.TransferSucceededEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class TransferLoggingListener {
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void logSuccess(TransferSucceededEvent event) {
        log.info("Перевод {} на сумму {} успешно выполнен",
                event.transferId(), event.amount());
    }
}
