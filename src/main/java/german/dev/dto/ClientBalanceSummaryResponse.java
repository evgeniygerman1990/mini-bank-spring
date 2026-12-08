package german.dev.dto;

import java.math.BigDecimal;

public record ClientBalanceSummaryResponse(
        String fullName,
        long accountCount,
        BigDecimal totalBalance,
        BigDecimal averageBalance
) {
}