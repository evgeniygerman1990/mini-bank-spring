package german.dev.dao.springdata;

import german.dev.audit.AuditEvent;
import german.dev.audit.AuditEventType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JpaAuditRepositoryTest {

    @Mock
    private AuditEventRepository auditEventRepository;

    @InjectMocks
    private JpaAuditRepository repository;

    private final AuditEvent successEvent = AuditEvent.fromDatabaseBuilder()
            .id(1L)
            .eventType(AuditEventType.TRANSFER_SUCCESS)
            .entityType("TRANSFER")
            .entityId(10L)
            .accountNumber("001")
            .message("Перевод выполнен успешно")
            .success(true)
            .createdAt(LocalDateTime.of(2026, 12, 18, 10, 30))
            .build();

    private final AuditEvent failedEvent = AuditEvent.fromDatabaseBuilder()
            .id(2L)
            .eventType(AuditEventType.TRANSFER_FAILED)
            .entityType("TRANSFER")
            .accountNumber("001")
            .message("Недостаточно средств")
            .success(false)
            .createdAt(LocalDateTime.of(2026, 12, 18, 11, 30))
            .build();

    @Test
    void shouldSaveAuditEvent() {
        AuditEvent event = AuditEvent.fromDatabaseBuilder()
                .eventType(AuditEventType.TRANSFER_SUCCESS)
                .entityType("TRANSFER")
                .entityId(10L)
                .accountNumber("001")
                .message("Перевод выполнен успешно")
                .success(true)
                .createdAt(LocalDateTime.of(2026, 12, 18, 10, 30))
                .build();

        repository.save(event);

        verify(auditEventRepository).save(event);
    }

    @Test
    void shouldFindAllEvents() {
        var pageable = PageRequest.of(0, 20);

        Page<AuditEvent> expected = new PageImpl<>(
                List.of(failedEvent, successEvent),
                pageable,
                2
        );

        when(auditEventRepository
                .findAllByOrderByCreatedAtDescIdDesc(pageable))
                .thenReturn(expected);

        assertSame(expected, repository.findAll(pageable));

        verify(auditEventRepository)
                .findAllByOrderByCreatedAtDescIdDesc(pageable);
    }

    @Test
    void shouldFindEventsByAccountNumber() {
        when(auditEventRepository
                .findByAccountNumberOrderByCreatedAtDescIdDesc("001"))
                .thenReturn(List.of(failedEvent, successEvent));

        assertEquals(
                List.of(failedEvent, successEvent),
                repository.findByAccountNumber("001")
        );

        verify(auditEventRepository)
                .findByAccountNumberOrderByCreatedAtDescIdDesc("001");
    }

    @Test
    void shouldFindFailedEvents() {
        when(auditEventRepository
                .findBySuccessFalseOrderByCreatedAtDescIdDesc())
                .thenReturn(List.of(failedEvent));

        assertEquals(
                List.of(failedEvent),
                repository.findFailedEvents()
        );

        verify(auditEventRepository)
                .findBySuccessFalseOrderByCreatedAtDescIdDesc();
    }

    @Test
    void shouldFindEventsByEventType() {
        var pageable = PageRequest.of(0, 20);

        AuditEventType eventType = AuditEventType.TRANSFER_FAILED;

        Page<AuditEvent> expected = new PageImpl<>(
                List.of(failedEvent), pageable, 1
        );

        when(auditEventRepository
                .findByEventTypeOrderByCreatedAtDescIdDesc(
                        eventType, pageable
                ))
                .thenReturn(expected);

        assertSame(
                expected,
                repository.findByEventType(eventType, pageable)
        );

        verify(auditEventRepository)
                .findByEventTypeOrderByCreatedAtDescIdDesc(
                        eventType, pageable
                );
    }
}