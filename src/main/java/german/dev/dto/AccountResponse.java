package german.dev.dto;

import german.dev.domain.AccountStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Информация о банковском счёте")
public record AccountResponse(

        @Schema(description = "Идентификатор счёта", example = "2")
        Long id,

        @Schema(description = "Идентификатор клиента", example = "1")
        Long clientId,

        @Schema(description = "Полное имя клиента", example = "Evgeniy")
        String clientFullName,

        @Schema(description = "Номер счёта", example = "002")
        String accountNumber,

        @Schema(description = "Валюта счёта", example = "RUB")
        String currency,

        @Schema(description = "Текущий баланс счёта", example = "850000.50")
        BigDecimal balance,

        @Schema(description = "Текущий статус счёта", example = "ACTIVE")
        AccountStatus status,

        @Schema(description = "Дата и время открытия счёта",
                example = "2025-03-12T14:30:00")
        LocalDateTime openedAt,

        @Schema(description = "Дата и время закрытия счёта",
                nullable = true)
        LocalDateTime closedAt
) {
}