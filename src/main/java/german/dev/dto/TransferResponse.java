package german.dev.dto;

import german.dev.domain.TransferStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransferResponse(
        Long id,
        String fromAccountNumber,
        String toAccountNumber,
        BigDecimal amount,
        TransferStatus status,
        String comment,
        LocalDateTime createdAt
) {
}