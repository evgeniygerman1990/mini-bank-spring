package german.dev.dto;

import german.dev.domain.AccountStatus;
import jakarta.validation.constraints.NotNull;

    public record UpdateAccountStatusRequest(
            @NotNull(message = "Новый статус счёта обязателен")
            AccountStatus status
    ) {
    }
