package german.dev.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@Profile("demo")
public class TransactionProxyDemo {

    public boolean callInternally() {
        return this.isTransactionActive();
    }

    @Transactional(readOnly = true)
    public boolean isTransactionActive() {
        return TransactionSynchronizationManager.isActualTransactionActive();
    }
}
