package german.dev.dto;

import german.dev.domain.AccountStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountResponse(
        Long id,
        Long clientId,
        String clientFullName,
        String accountNumber,
        String currency,
        BigDecimal balance,
        AccountStatus status,
        LocalDateTime openedAt,
        LocalDateTime closedAt
) {
}
