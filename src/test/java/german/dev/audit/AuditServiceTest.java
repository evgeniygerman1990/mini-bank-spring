package german.dev.audit;

import german.dev.repository.AuditRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuditRepository auditRepository;

    @InjectMocks
    private AuditService auditService;

    private final AuditEvent auditEvent = new AuditEvent(
            AuditEventType.TRANSFER_SUCCESS,
            "TRANSFER",
            1L,
            "001",
            "Тестовое событие",
            true,
            LocalDateTime.of(2026, 12, 18, 10, 0)
    );

    @Test
    void shouldSaveSuccessfulEvent() {
        auditService.saveSuccessEvent(
                AuditEventType.TRANSFER_SUCCESS,
                "TRANSFER",
                1L,
                "001",
                "Успешная операция"
        );

        ArgumentCaptor<AuditEvent> captor =
                ArgumentCaptor.forClass(AuditEvent.class);

        verify(auditRepository).save(captor.capture());

        AuditEvent savedEvent = captor.getValue();

        assertEquals(AuditEventType.TRANSFER_SUCCESS, savedEvent.getEventType());
        assertEquals("TRANSFER", savedEvent.getEntityType());
        assertEquals(1L, savedEvent.getEntityId());
        assertEquals("001", savedEvent.getAccountNumber());
        assertEquals("Успешная операция", savedEvent.getMessage());
        assertTrue(savedEvent.isSuccess());
        assertNotNull(savedEvent.getCreatedAt());
    }

    private static Stream<Arguments> accountNumberScenarios() {
        return Stream.of(
                Arguments.of(null, null),
                Arguments.of("001", "001"),
                Arguments.of("😀".repeat(50), "😀".repeat(50)),
                Arguments.of("😀".repeat(51), null),
                Arguments.of("a".repeat(51), null)
        );
    }

    @ParameterizedTest
    @MethodSource("accountNumberScenarios")
    void shouldSaveFailedEventAndSanitizeAccountNumber(
            String accountNumber,
            String expectedAccountNumber
    ) {
        auditService.saveFailedEvent(
                AuditEventType.TRANSFER_FAILED,
                "TRANSFER",
                null,
                accountNumber,
                "Операция отклонена"
        );

        ArgumentCaptor<AuditEvent> captor =
                ArgumentCaptor.forClass(AuditEvent.class);

        verify(auditRepository).save(captor.capture());

        AuditEvent savedEvent = captor.getValue();

        assertEquals(AuditEventType.TRANSFER_FAILED, savedEvent.getEventType());
        assertEquals("TRANSFER", savedEvent.getEntityType());
        assertNull(savedEvent.getEntityId());
        assertEquals(expectedAccountNumber, savedEvent.getAccountNumber());
        assertEquals("Операция отклонена", savedEvent.getMessage());
        assertFalse(savedEvent.isSuccess());
        assertNotNull(savedEvent.getCreatedAt());
    }

    @Test
    void shouldFindAllEvents() {
        var pageable = PageRequest.of(0, 20);

        Page<AuditEvent> expected =
                new PageImpl<>(List.of(auditEvent), pageable, 1);

        when(auditRepository.findAll(pageable))
                .thenReturn(expected);

        assertSame(expected, auditService.findAll(pageable));

        verify(auditRepository).findAll(pageable);
    }

    @Test
    void shouldFindEventsByAccountNumber() {
        when(auditRepository.findByAccountNumber("001"))
                .thenReturn(List.of(auditEvent));

        assertEquals(
                List.of(auditEvent),
                auditService.findByAccountNumber("001")
        );

        verify(auditRepository).findByAccountNumber("001");
    }

    @Test
    void shouldFindFailedEvents() {
        AuditEvent failedEvent = new AuditEvent(
                AuditEventType.TRANSFER_FAILED,
                "TRANSFER",
                null,
                "001",
                "Операция отклонена",
                false,
                LocalDateTime.of(2026, 12, 18, 10, 0)
        );

        when(auditRepository.findFailedEvents())
                .thenReturn(List.of(failedEvent));

        assertEquals(
                List.of(failedEvent),
                auditService.findFailedEvents()
        );

        verify(auditRepository).findFailedEvents();
    }

    @Test
    void shouldFindEventsByEventType() {
        var pageable = PageRequest.of(0, 20);

        Page<AuditEvent> expected =
                new PageImpl<>(List.of(auditEvent), pageable, 1);

        when(auditRepository.findByEventType(
                AuditEventType.TRANSFER_SUCCESS,
                pageable
        )).thenReturn(expected);

        assertSame(
                expected,
                auditService.findByEventType(
                        AuditEventType.TRANSFER_SUCCESS,
                        pageable
                )
        );

        verify(auditRepository).findByEventType(
                AuditEventType.TRANSFER_SUCCESS,
                pageable
        );
    }
}