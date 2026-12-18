package german.dev.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Запрос на выполнение банковского перевода")
public record TransferRequest(

        @Schema(description = "Номер счёта отправителя", example = "002")
        @NotBlank(message = "Номер счёта отправителя обязателен")
        @Size(max = 255, message = "Номер счёта отправителя должен содержать не более 255 символов")
        String fromAccountNumber,

        @Schema(description = "Номер счёта получателя", example = "004")
        @NotBlank(message = "Номер счёта получателя обязателен")
        @Size(max = 255, message = "Номер счёта получателя должен содержать не более 255 символов")
        String toAccountNumber,

        @Schema(description = "Сумма перевода", example = "100.00")
        @NotNull(message = "Сумма перевода обязательна")
        @Positive(message = "Сумма перевода должна быть положительной")
        BigDecimal amount,

        @Schema(description = "Комментарий к переводу", example = "Оплата услуг")
        String comment
) {
}