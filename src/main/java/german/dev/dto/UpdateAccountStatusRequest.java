package german.dev.dto;

import german.dev.domain.AccountStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Запрос на изменение статуса банковского счёта")
public record UpdateAccountStatusRequest(

        @Schema(description = "Новый статус счёта", example = "BLOCKED")
        @NotNull(message = "Новый статус счёта обязателен")
        AccountStatus status
) {
}