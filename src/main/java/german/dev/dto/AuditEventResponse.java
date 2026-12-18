package german.dev.dto;

import german.dev.audit.AuditEventType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Информация о событии аудита банковской операции")
public record AuditEventResponse(

        @Schema(description = "Идентификатор события аудита", example = "1")
        Long id,

        @Schema(description = "Тип события аудита")
        AuditEventType eventType,

        @Schema(description = "Тип сущности, связанной с событием")
        String entityType,

        @Schema(description = "Идентификатор связанной сущности",
                example = "2", nullable = true)
        Long entityId,

        @Schema(description = "Номер банковского счёта",
                example = "002", nullable = true)
        String accountNumber,

        @Schema(description = "Описание события аудита")
        String message,

        @Schema(description = "Признак успешного выполнения операции",
                example = "true")
        boolean success,

        @Schema(description = "Дата и время регистрации события",
                example = "2026-12-18T10:30:00")
        LocalDateTime createdAt
) {
}