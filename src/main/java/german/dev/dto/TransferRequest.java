package german.dev.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransferRequest(
        @NotBlank(message = "Номер счёта отправителя обязателен") String fromAccountNumber,
        @NotBlank(message = "Номер счёта получателя обязателен") String toAccountNumber,
        @NotNull(message = "Сумма перевода обязательна") BigDecimal amount,
        String comment
) {
}
