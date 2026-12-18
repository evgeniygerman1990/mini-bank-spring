package german.dev.dao.jdbc;

import german.dev.audit.AuditEvent;
import german.dev.audit.AuditEventType;
import german.dev.config.PersistenceModes;
import german.dev.dao.jdbc.mapper.AuditEventRowMapper;
import german.dev.repository.AuditRepository;
import german.dev.util.QueryLoader;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcOperations;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.util.List;
import java.util.Map;

@Repository
@Profile(PersistenceModes.JDBC)
public class AuditEventDao implements AuditRepository {

    private final NamedParameterJdbcOperations namedParameterJdbcOperations;
    private final AuditEventRowMapper auditEventRowMapper;

    private final String saveSql;
    private final String findAllSql;
    private final String countAllSql;
    private final String findByAccountNumberSql;
    private final String findFailedEventsSql;
    private final String findByEventTypeSql;
    private final String countByEventTypeSql;

    public AuditEventDao(NamedParameterJdbcOperations namedParameterJdbcOperations,
                         AuditEventRowMapper auditEventRowMapper,
                         QueryLoader queryLoader) {
        this.namedParameterJdbcOperations = namedParameterJdbcOperations;
        this.auditEventRowMapper = auditEventRowMapper;
        this.saveSql = queryLoader.load("sql/audit/save.sql");
        this.findAllSql = queryLoader.load("sql/audit/find_all.sql");
        this.countAllSql = queryLoader.load("sql/audit/count_all.sql");
        this.findByAccountNumberSql = queryLoader.load("sql/audit/find_by_account_number.sql");
        this.findFailedEventsSql = queryLoader.load("sql/audit/find_failed_events.sql");
        this.findByEventTypeSql = queryLoader.load("sql/audit/find_by_event_type.sql");
        this.countByEventTypeSql = queryLoader.load("sql/audit/count_by_event_type.sql");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void save(AuditEvent event) {
        namedParameterJdbcOperations.update(saveSql, new MapSqlParameterSource()
                .addValue("eventType", event.getEventType().name())
                .addValue("entityType", event.getEntityType())
                .addValue("entityId", event.getEntityId(), Types.BIGINT)
                .addValue("accountNumber", event.getAccountNumber(), Types.VARCHAR)
                .addValue("message", event.getMessage(), Types.VARCHAR)
                .addValue("success", event.isSuccess(), Types.BOOLEAN)
                .addValue("createdAt", event.getCreatedAt(), Types.TIMESTAMP));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditEvent> findAll(Pageable pageable) {
        List<AuditEvent> content = namedParameterJdbcOperations.query(
                findAllSql,
                Map.of(
                        "limit", pageable.getPageSize(),
                        "offset", pageable.getOffset()
                ),
                auditEventRowMapper
        );

        Long total = namedParameterJdbcOperations.queryForObject(
                countAllSql,
                Map.of(),
                Long.class
        );

        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public List<AuditEvent> findByAccountNumber(String accountNumber) {
        return namedParameterJdbcOperations.query(
                findByAccountNumberSql,
                Map.of("accountNumber", accountNumber),
                auditEventRowMapper
        );
    }

    @Override
    public List<AuditEvent> findFailedEvents() {
        return namedParameterJdbcOperations.query(
                findFailedEventsSql,
                Map.of(),
                auditEventRowMapper
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditEvent> findByEventType(
            AuditEventType eventType,
            Pageable pageable
    ) {
        List<AuditEvent> content = namedParameterJdbcOperations.query(
                findByEventTypeSql,
                Map.of(
                        "eventType", eventType.name(),
                        "limit", pageable.getPageSize(),
                        "offset", pageable.getOffset()
                ),
                auditEventRowMapper
        );

        Long total = namedParameterJdbcOperations.queryForObject(
                countByEventTypeSql,
                Map.of("eventType", eventType.name()),
                Long.class
        );

        return new PageImpl<>(content, pageable, total);
    }
}