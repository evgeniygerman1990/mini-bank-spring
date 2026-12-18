package german.dev.dao.jdbc.mapper;

import german.dev.audit.AuditEvent;
import german.dev.audit.AuditEventType;
import german.dev.config.PersistenceModes;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

@Component
@Profile(PersistenceModes.JDBC)
public class AuditEventRowMapper implements RowMapper<AuditEvent> {

    @Override
    public AuditEvent mapRow(ResultSet rs, int rowNum) throws SQLException {
        return AuditEvent.fromDatabaseBuilder()
                .id(rs.getLong("id"))
                .eventType(AuditEventType.valueOf(rs.getString("event_type")))
                .entityType(rs.getString("entity_type"))
                .entityId(rs.getObject("entity_id", Long.class))
                .accountNumber(rs.getString("account_number"))
                .message(rs.getString("message"))
                .success(rs.getBoolean("success"))
                .createdAt(rs.getObject("created_at", LocalDateTime.class))
                .build();
    }
}