package german.dev.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Информация о клиенте с суммарным балансом выше заданного порога")
public record RichClientResponse(

        @Schema(description = "Полное имя клиента", example = "Tom")
        String fullName,

        @Schema(description = "Количество банковских счетов", example = "2")
        long accountCount,

        @Schema(description = "Суммарное значение балансов счетов",
                example = "750000.00")
        BigDecimal totalBalance,

        @Schema(description = "Среднее значение баланса счёта",
                example = "375000.00")
        BigDecimal averageBalance
) {
}