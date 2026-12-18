package german.dev.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Отчёт по банковским счетам клиента")
public record ClientAccountsReportResponse(

        @Schema(description = "Идентификатор клиента", example = "1")
        Long clientId,

        @Schema(description = "Полное имя клиента",
                example = "Evgeniy", nullable = true)
        String clientName,

        @Schema(description = "Список банковских счетов клиента")
        List<AccountResponse> accounts
) {
}