package german.dev.demo;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@Profile("demo")
public class TransactionProxyDemoRunner implements ApplicationRunner {

    private final TransactionProxyDemo transactionProxyDemo;
    @Override
    public void run(ApplicationArguments args) {
        log.info("Внутренний вызов, транзакция активна: {}",
                transactionProxyDemo.callInternally());
        log.info("Вызов через Spring-прокси, транзакция активна: {}",
                transactionProxyDemo.isTransactionActive());
    }
}
