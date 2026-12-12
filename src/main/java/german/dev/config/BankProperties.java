package german.dev.config;

import german.dev.validation.MoneyLimits;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.Getter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import java.math.BigDecimal;

@Getter
@ConfigurationProperties(BankProperties.PREFIX)
@Validated
public class BankProperties {

    static final String PREFIX = "bank";
    @Valid
    private final Transfer transfer = new Transfer();
    @Valid
    private final Audit audit = new Audit();

    @Data
    public static class Transfer {
        @NotNull(message = "Максимальная сумма перевода должна быть задана")
        @Positive(message = "Максимальная сумма перевода должна быть положительной")
        @DecimalMax(value = MoneyLimits.UPPER_BOUND_EXCLUSIVE_VALUE,
                inclusive = false,
                message = "Максимальная сумма перевода превышает допустимый предел")
        private BigDecimal maxAmount;
        private boolean allowSameCurrencyOnly = true;
    }

    @Data
    public static class Audit {
        private boolean enabled;
    }
}
