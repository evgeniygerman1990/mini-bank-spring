package german.dev.mapper;

import german.dev.audit.AuditEvent;
import german.dev.dto.AuditEventResponse;

public final class AuditEventMapper {

    private AuditEventMapper() {
    }

    public static AuditEventResponse toResponse(AuditEvent event) {
        return new AuditEventResponse(
                event.getId(),
                event.getEventType(),
                event.getEntityType(),
                event.getEntityId(),
                event.getAccountNumber(),
                event.getMessage(),
                event.isSuccess(),
                event.getCreatedAt()
        );
    }
}
