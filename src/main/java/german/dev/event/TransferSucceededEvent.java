package german.dev.event;

import java.math.BigDecimal;

public record TransferSucceededEvent(
        Long transferId,
        Long fromAccountId,
        Long toAccountId,
        String fromAccountNumber,
        BigDecimal amount
) {
}
