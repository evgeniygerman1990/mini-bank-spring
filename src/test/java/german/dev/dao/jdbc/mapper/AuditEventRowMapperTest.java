package german.dev.dao.jdbc.mapper;

import german.dev.audit.AuditEvent;
import german.dev.audit.AuditEventType;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditEventRowMapperTest {

    @Mock
    private ResultSet resultSet;

    private final AuditEventRowMapper rowMapper =
            new AuditEventRowMapper();

    private static Stream<Arguments> auditEventScenarios() {
        return Stream.of(
                Arguments.of(
                        AuditEventType.TRANSFER_SUCCESS,
                        10L,
                        "001",
                        "Перевод выполнен успешно",
                        true
                ),
                Arguments.of(
                        AuditEventType.TRANSFER_FAILED,
                        null,
                        "001",
                        "Недостаточно средств",
                        false
                ),
                Arguments.of(
                        AuditEventType.TRANSFER_FAILED,
                        null,
                        null,
                        "Некорректный номер счёта",
                        false
                )
        );
    }

    @ParameterizedTest
    @MethodSource("auditEventScenarios")
    void shouldMapAuditEvent(
            AuditEventType eventType,
            Long entityId,
            String accountNumber,
            String message,
            boolean success
    ) throws SQLException {

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 12, 18, 10, 30);

        when(resultSet.getLong("id")).thenReturn(1L);

        when(resultSet.getString("event_type"))
                .thenReturn(eventType.name());

        when(resultSet.getString("entity_type"))
                .thenReturn("TRANSFER");

        when(resultSet.getObject("entity_id", Long.class))
                .thenReturn(entityId);

        when(resultSet.getString("account_number"))
                .thenReturn(accountNumber);

        when(resultSet.getString("message"))
                .thenReturn(message);

        when(resultSet.getBoolean("success"))
                .thenReturn(success);

        when(resultSet.getObject("created_at", LocalDateTime.class))
                .thenReturn(createdAt);

        AuditEvent event = rowMapper.mapRow(resultSet, 0);

        assertEquals(1L, event.getId());
        assertEquals(eventType, event.getEventType());
        assertEquals("TRANSFER", event.getEntityType());
        assertEquals(entityId, event.getEntityId());
        assertEquals(accountNumber, event.getAccountNumber());
        assertEquals(message, event.getMessage());
        assertEquals(success, event.isSuccess());
        assertEquals(createdAt, event.getCreatedAt());
    }
}