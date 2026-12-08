package german.dev.mapper;

import german.dev.audit.AuditEvent;
import german.dev.dto.AuditEventResponse;
import org.springframework.stereotype.Component;

@Component
public final class AuditEventMapper {

    public AuditEventResponse toResponse(AuditEvent event) {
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
