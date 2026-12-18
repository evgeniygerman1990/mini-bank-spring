package german.dev.dto;

import german.dev.domain.TransferStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(description = "Запись истории переводов по банковскому счёту")
public record AccountTransferHistoryResponse(

        @Schema(description = "Идентификатор перевода", example = "1")
        Long transferId,

        @Schema(description = "Дата и время создания перевода",
                example = "2026-12-18T10:30:00Z")
        Instant createdAt,

        @Schema(description = "Направление операции относительно запрашиваемого счёта",
                example = "OUTCOME")
        String operationType,

        @Schema(description = "Номер счёта отправителя", example = "002")
        String fromAccountNumber,

        @Schema(description = "Номер счёта получателя", example = "004")
        String toAccountNumber,

        @Schema(description = "Сумма перевода", example = "100.00")
        BigDecimal amount,

        @Schema(description = "Статус перевода", example = "SUCCESS")
        TransferStatus status,

        @Schema(description = "Комментарий к переводу",
                example = "Оплата услуг", nullable = true)
        String comment
) {
}