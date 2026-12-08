package german.dev.dto;

import german.dev.domain.TransferStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountTransferHistoryResponse(
        Long transferId,
        Instant createdAt,
        String operationType,
        String fromAccountNumber,
        String toAccountNumber,
        BigDecimal amount,
        TransferStatus status,
        String comment
) {
}