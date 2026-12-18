package german.dev.listener;

import german.dev.audit.AuditEventType;
import german.dev.audit.AuditService;
import german.dev.event.TransferFailedEvent;
import german.dev.event.TransferSucceededEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class TransferEventListenerTest {

    @Mock
    private AuditService auditService;

    @InjectMocks
    private TransferEventListener listener;

    private final TransferSucceededEvent succeededEvent =
            new TransferSucceededEvent(
                    10L,
                    1L,
                    2L,
                    "001",
                    new BigDecimal("500.50")
            );

    private final TransferFailedEvent failedEvent =
            new TransferFailedEvent(
                    "001",
                    "002",
                    new BigDecimal("500.50"),
                    "Недостаточно средств"
            );

    @Test
    void shouldSaveSuccessfulTransferEvent() {
        listener.handleTransferSuccess(succeededEvent);

        verify(auditService).saveSuccessEvent(
                AuditEventType.TRANSFER_SUCCESS,
                "TRANSFER",
                10L,
                "001",
                "Перевод со счёта ID 1 на счёт ID 2 на сумму 500.50"
        );

        verifyNoMoreInteractions(auditService);
    }

    @Test
    void shouldSaveFailedTransferEvent() {
        listener.handleTransferFailure(failedEvent);

        verify(auditService).saveFailedEvent(
                AuditEventType.TRANSFER_FAILED,
                "TRANSFER",
                null,
                "001",
                "Недостаточно средств"
        );

        verifyNoMoreInteractions(auditService);
    }

    @Test
    void shouldHandleAuditFailureAfterSuccessfulTransfer() {
        doThrow(new IllegalStateException("Ошибка сохранения аудита"))
                .when(auditService)
                .saveSuccessEvent(
                        AuditEventType.TRANSFER_SUCCESS,
                        "TRANSFER",
                        10L,
                        "001",
                        "Перевод со счёта ID 1 на счёт ID 2 на сумму 500.50"
                );

        assertDoesNotThrow(
                () -> listener.handleTransferSuccess(succeededEvent)
        );

        verify(auditService).saveSuccessEvent(
                AuditEventType.TRANSFER_SUCCESS,
                "TRANSFER",
                10L,
                "001",
                "Перевод со счёта ID 1 на счёт ID 2 на сумму 500.50"
        );
    }

    @Test
    void shouldHandleAuditFailureAfterFailedTransfer() {
        doThrow(new IllegalStateException("Ошибка сохранения аудита"))
                .when(auditService)
                .saveFailedEvent(
                        AuditEventType.TRANSFER_FAILED,
                        "TRANSFER",
                        null,
                        "001",
                        "Недостаточно средств"
                );

        assertDoesNotThrow(
                () -> listener.handleTransferFailure(failedEvent)
        );

        verify(auditService).saveFailedEvent(
                AuditEventType.TRANSFER_FAILED,
                "TRANSFER",
                null,
                "001",
                "Недостаточно средств"
        );
    }
}