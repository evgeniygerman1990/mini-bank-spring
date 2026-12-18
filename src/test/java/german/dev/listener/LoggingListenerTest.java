package german.dev.listener;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import german.dev.domain.AccountStatus;
import german.dev.event.AccountStatusChangedEvent;
import german.dev.event.TransferSucceededEvent;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoggingListenerTest {

    @Test
    void shouldLogAccountStatusChange() {
        AccountStatusLoggingListener listener =
                new AccountStatusLoggingListener();

        AccountStatusChangedEvent event =
                new AccountStatusChangedEvent(
                        1L,
                        "001",
                        AccountStatus.ACTIVE,
                        AccountStatus.BLOCKED
                );

        assertLogMessage(
                AccountStatusLoggingListener.class,
                () -> listener.logStatusChange(event),
                "Статус счёта ID 1 изменён с ACTIVE на BLOCKED"
        );
    }

    @Test
    void shouldLogSuccessfulTransfer() {
        TransferLoggingListener listener =
                new TransferLoggingListener();

        TransferSucceededEvent event =
                new TransferSucceededEvent(
                        10L,
                        1L,
                        2L,
                        "001",
                        new BigDecimal("500.50")
                );

        assertLogMessage(
                TransferLoggingListener.class,
                () -> listener.logSuccess(event),
                "Перевод 10 успешно выполнен"
        );
    }

    private void assertLogMessage(
            Class<?> listenerClass,
            Runnable action,
            String expectedMessage
    ) {
        Logger logger =
                (Logger) LoggerFactory.getLogger(listenerClass);

        Level previousLevel = logger.getLevel();

        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();

        logger.addAppender(appender);
        logger.setLevel(Level.INFO);

        try {
            action.run();

            assertEquals(1, appender.list.size());

            ILoggingEvent logEvent = appender.list.getFirst();

            assertEquals(Level.INFO, logEvent.getLevel());
            assertEquals(expectedMessage, logEvent.getFormattedMessage());
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(previousLevel);
            appender.stop();
        }
    }
}