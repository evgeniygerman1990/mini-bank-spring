package german.dev.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TransferRequest(
        @NotBlank(message = "Номер счёта отправителя обязателен")
        @Size(max = 255, message = "Номер счёта отправителя должен содержать не более 255 символов")
        String fromAccountNumber,
        @NotBlank(message = "Номер счёта получателя обязателен")
        @Size(max = 255, message = "Номер счёта получателя должен содержать не более 255 символов")
        String toAccountNumber,
        @NotNull(message = "Сумма перевода обязательна")
        @Positive(message = "Сумма перевода должна быть положительной")
        BigDecimal amount,
        String comment
) {
}
