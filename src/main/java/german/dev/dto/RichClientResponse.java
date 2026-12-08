package german.dev.dto;

import java.math.BigDecimal;

public record RichClientResponse(
        String fullName,
        long accountCount,
        BigDecimal totalBalance,
        BigDecimal averageBalance
) {
}