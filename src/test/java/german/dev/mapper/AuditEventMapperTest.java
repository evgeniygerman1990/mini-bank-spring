package german.dev.mapper;

import german.dev.audit.AuditEvent;
import german.dev.audit.AuditEventType;
import german.dev.dto.AuditEventResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuditEventMapperTest {

    private final AuditEventMapper auditEventMapper = new AuditEventMapper();

    private static final AuditEventType EVENT_TYPE =
            AuditEventType.values()[0];

    private static final LocalDateTime CREATED_AT =
            LocalDateTime.of(2026, 1, 15, 10, 30);

    @Test
    void shouldMapSuccessfulAuditEvent() {
        AuditEvent event = AuditEvent.fromDatabaseBuilder()
                .id(1L)
                .eventType(EVENT_TYPE)
                .entityType("TRANSFER")
                .entityId(10L)
                .accountNumber("001")
                .message("Перевод выполнен успешно")
                .success(true)
                .createdAt(CREATED_AT)
                .build();

        AuditEventResponse result = auditEventMapper.toResponse(event);

        AuditEventResponse expected = new AuditEventResponse(
                1L,
                EVENT_TYPE,
                "TRANSFER",
                10L,
                "001",
                "Перевод выполнен успешно",
                true,
                CREATED_AT
        );

        assertEquals(expected, result);
    }

    @Test
    void shouldMapFailedAuditEventWithOptionalFieldsMissing() {
        AuditEvent event = AuditEvent.fromDatabaseBuilder()
                .id(2L)
                .eventType(EVENT_TYPE)
                .entityType("TRANSFER")
                .entityId(null)
                .accountNumber(null)
                .message("Перевод отклонён")
                .success(false)
                .createdAt(CREATED_AT)
                .build();

        AuditEventResponse result = auditEventMapper.toResponse(event);

        AuditEventResponse expected = new AuditEventResponse(
                2L,
                EVENT_TYPE,
                "TRANSFER",
                null,
                null,
                "Перевод отклонён",
                false,
                CREATED_AT
        );

        assertEquals(expected, result);
    }
}