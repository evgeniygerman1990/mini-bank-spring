package german.dev.listener;

import german.dev.audit.AuditEventType;
import german.dev.audit.AuditService;
import german.dev.domain.AccountStatus;
import german.dev.event.AccountStatusChangedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class AccountEventListenerTest {

    @Mock
    private AuditService auditService;

    @InjectMocks
    private AccountEventListener listener;

    private final AccountStatusChangedEvent event =
            new AccountStatusChangedEvent(
                    1L,
                    "001",
                    AccountStatus.ACTIVE,
                    AccountStatus.BLOCKED
            );

    @Test
    void shouldSaveAccountStatusChangedEvent() {
        listener.handleAccountStatusChanged(event);

        verify(auditService).saveSuccessEvent(
                AuditEventType.ACCOUNT_STATUS_CHANGED,
                "ACCOUNT",
                1L,
                "001",
                "Статус счёта изменён с ACTIVE на BLOCKED"
        );

        verifyNoMoreInteractions(auditService);
    }

    @Test
    void shouldHandleAuditServiceFailure() {
        doThrow(new IllegalStateException("Ошибка сохранения аудита"))
                .when(auditService)
                .saveSuccessEvent(
                        AuditEventType.ACCOUNT_STATUS_CHANGED,
                        "ACCOUNT",
                        1L,
                        "001",
                        "Статус счёта изменён с ACTIVE на BLOCKED"
                );

        assertDoesNotThrow(
                () -> listener.handleAccountStatusChanged(event)
        );

        verify(auditService).saveSuccessEvent(
                AuditEventType.ACCOUNT_STATUS_CHANGED,
                "ACCOUNT",
                1L,
                "001",
                "Статус счёта изменён с ACTIVE на BLOCKED"
        );
    }
}