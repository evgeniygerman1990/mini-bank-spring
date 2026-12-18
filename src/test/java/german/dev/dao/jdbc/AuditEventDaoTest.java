package german.dev.dao.jdbc;

import german.dev.audit.AuditEvent;
import german.dev.audit.AuditEventType;
import german.dev.dao.jdbc.mapper.AuditEventRowMapper;
import german.dev.util.QueryLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcOperations;

import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditEventDaoTest {

    private static final String SQL_PATH = "sql/audit/";

    private static final LocalDateTime CREATED_AT =
            LocalDateTime.of(2026, 12, 18, 10, 30);

    @Mock
    private NamedParameterJdbcOperations jdbcOperations;

    @Mock
    private AuditEventRowMapper auditEventRowMapper;

    @Mock
    private QueryLoader queryLoader;

    private AuditEventDao auditEventDao;

    private final AuditEvent successEvent = AuditEvent.fromDatabaseBuilder()
            .id(1L)
            .eventType(AuditEventType.TRANSFER_SUCCESS)
            .entityType("TRANSFER")
            .entityId(10L)
            .accountNumber("001")
            .message("Перевод выполнен успешно")
            .success(true)
            .createdAt(CREATED_AT)
            .build();

    private final AuditEvent failedEvent = AuditEvent.fromDatabaseBuilder()
            .id(2L)
            .eventType(AuditEventType.TRANSFER_FAILED)
            .entityType("TRANSFER")
            .entityId(null)
            .accountNumber("001")
            .message("Недостаточно средств")
            .success(false)
            .createdAt(CREATED_AT)
            .build();

    @BeforeEach
    void setUp() {
        when(queryLoader.load(anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        auditEventDao = new AuditEventDao(
                jdbcOperations,
                auditEventRowMapper,
                queryLoader
        );
    }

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
                        null,
                        "Перевод отклонён",
                        false
                )
        );
    }

    @ParameterizedTest
    @MethodSource("auditEventScenarios")
    void shouldSaveAuditEvent(
            AuditEventType eventType,
            Long entityId,
            String accountNumber,
            String message,
            boolean success
    ) {
        AuditEvent event = AuditEvent.fromDatabaseBuilder()
                .eventType(eventType)
                .entityType("TRANSFER")
                .entityId(entityId)
                .accountNumber(accountNumber)
                .message(message)
                .success(success)
                .createdAt(CREATED_AT)
                .build();

        auditEventDao.save(event);

        ArgumentCaptor<MapSqlParameterSource> captor =
                ArgumentCaptor.forClass(MapSqlParameterSource.class);

        verify(jdbcOperations).update(
                eq(SQL_PATH + "save.sql"),
                captor.capture()
        );

        MapSqlParameterSource parameters = captor.getValue();

        assertEquals(eventType.name(), parameters.getValue("eventType"));
        assertEquals("TRANSFER", parameters.getValue("entityType"));
        assertEquals(entityId, parameters.getValue("entityId"));
        assertEquals(accountNumber, parameters.getValue("accountNumber"));
        assertEquals(message, parameters.getValue("message"));
        assertEquals(success, parameters.getValue("success"));
        assertEquals(CREATED_AT, parameters.getValue("createdAt"));

        assertEquals(Types.BIGINT, parameters.getSqlType("entityId"));
        assertEquals(Types.VARCHAR, parameters.getSqlType("accountNumber"));
        assertEquals(Types.VARCHAR, parameters.getSqlType("message"));
        assertEquals(Types.BOOLEAN, parameters.getSqlType("success"));
        assertEquals(Types.TIMESTAMP, parameters.getSqlType("createdAt"));
    }

    @Test
    void shouldFindAllEventsWithPagination() {
        PageRequest pageable = PageRequest.of(2, 2);

        var parameters = Map.of(
                "limit", 2,
                "offset", 4L
        );

        when(jdbcOperations.query(
                SQL_PATH + "find_all.sql",
                parameters,
                auditEventRowMapper
        )).thenReturn(List.of(successEvent));

        when(jdbcOperations.queryForObject(
                SQL_PATH + "count_all.sql",
                Map.of(),
                Long.class
        )).thenReturn(5L);

        Page<AuditEvent> result = auditEventDao.findAll(pageable);

        assertEquals(List.of(successEvent), result.getContent());
        assertEquals(2, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(5L, result.getTotalElements());
        assertEquals(3, result.getTotalPages());

        verify(jdbcOperations).query(
                SQL_PATH + "find_all.sql",
                parameters,
                auditEventRowMapper
        );

        verify(jdbcOperations).queryForObject(
                SQL_PATH + "count_all.sql",
                Map.of(),
                Long.class
        );
    }

    @Test
    void shouldReturnEmptyPage() {
        PageRequest pageable = PageRequest.of(0, 20);

        var parameters = Map.of(
                "limit", 20,
                "offset", 0L
        );

        when(jdbcOperations.query(
                SQL_PATH + "find_all.sql",
                parameters,
                auditEventRowMapper
        )).thenReturn(List.of());

        when(jdbcOperations.queryForObject(
                SQL_PATH + "count_all.sql",
                Map.of(),
                Long.class
        )).thenReturn(0L);

        Page<AuditEvent> result = auditEventDao.findAll(pageable);

        assertTrue(result.isEmpty());
        assertEquals(0L, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
    }

    @Test
    void shouldFindEventsByAccountNumber() {
        String sql = SQL_PATH + "find_by_account_number.sql";

        var parameters = Map.of("accountNumber", "001");

        when(jdbcOperations.query(
                sql, parameters, auditEventRowMapper
        )).thenReturn(List.of(successEvent, failedEvent));

        assertEquals(
                List.of(successEvent, failedEvent),
                auditEventDao.findByAccountNumber("001")
        );

        verify(jdbcOperations).query(
                sql, parameters, auditEventRowMapper
        );
    }

    @Test
    void shouldFindFailedEvents() {
        String sql = SQL_PATH + "find_failed_events.sql";

        when(jdbcOperations.query(
                sql, Map.of(), auditEventRowMapper
        )).thenReturn(List.of(failedEvent));

        assertEquals(
                List.of(failedEvent),
                auditEventDao.findFailedEvents()
        );

        verify(jdbcOperations).query(
                sql, Map.of(), auditEventRowMapper
        );
    }

    @Test
    void shouldFindEventsByTypeWithPagination() {
        PageRequest pageable = PageRequest.of(1, 2);

        AuditEventType eventType = AuditEventType.TRANSFER_FAILED;

        var queryParameters = Map.of(
                "eventType", eventType.name(),
                "limit", 2,
                "offset", 2L
        );

        var countParameters = Map.of(
                "eventType", eventType.name()
        );

        when(jdbcOperations.query(
                SQL_PATH + "find_by_event_type.sql",
                queryParameters,
                auditEventRowMapper
        )).thenReturn(List.of(failedEvent));

        when(jdbcOperations.queryForObject(
                SQL_PATH + "count_by_event_type.sql",
                countParameters,
                Long.class
        )).thenReturn(3L);

        Page<AuditEvent> result =
                auditEventDao.findByEventType(eventType, pageable);

        assertEquals(List.of(failedEvent), result.getContent());
        assertEquals(1, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(3L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());

        verify(jdbcOperations).query(
                SQL_PATH + "find_by_event_type.sql",
                queryParameters,
                auditEventRowMapper
        );

        verify(jdbcOperations).queryForObject(
                SQL_PATH + "count_by_event_type.sql",
                countParameters,
                Long.class
        );
    }
}