package german.dev.dto;

import german.dev.domain.AccountStatus;
import german.dev.domain.Currency;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountResponse(
        Long id,
        String accountNumber,
        BigDecimal balance,
        Currency currency,
        AccountStatus status,
        Instant openedAt,
        Instant closedAt,
        Long clientId
) {
}
