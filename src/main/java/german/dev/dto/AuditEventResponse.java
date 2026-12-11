package german.dev.dto;

import german.dev.audit.AuditEventType;

import java.time.LocalDateTime;

public record AuditEventResponse(
        Long id,
        AuditEventType eventType,
        String entityType,
        Long entityId,
        String accountNumber,
        String message,
        boolean success,
        LocalDateTime createdAt
) {
}