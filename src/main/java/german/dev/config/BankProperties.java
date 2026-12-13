package german.dev.config;

import german.dev.validation.MoneyLimits;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

@Getter
@ConfigurationProperties(BankProperties.PREFIX)
@Validated
public class BankProperties {

    static final String PREFIX = "bank";
    @Valid
    private final Transfer transfer;
    @Valid
    private final Audit audit;

    public BankProperties(@DefaultValue Transfer transfer, @DefaultValue Audit audit) {
        this.transfer = transfer;
        this.audit = audit;
    }

    @Getter
    public static class Transfer {
        @NotNull(message = "Максимальная сумма перевода должна быть задана")
        @Positive(message = "Максимальная сумма перевода должна быть положительной")
        @DecimalMax(value = MoneyLimits.UPPER_BOUND_EXCLUSIVE_VALUE,
                inclusive = false,
                message = "Максимальная сумма перевода превышает допустимый предел")
        private final BigDecimal maxAmount;
        private final boolean allowSameCurrencyOnly;

        public Transfer(BigDecimal maxAmount, @DefaultValue("true") boolean allowSameCurrencyOnly) {
            this.maxAmount = maxAmount;
            this.allowSameCurrencyOnly = allowSameCurrencyOnly;
        }
    }

    @Getter
    public static class Audit {

        private final boolean enabled;

        public Audit(@DefaultValue("false") boolean enabled) {
            this.enabled = enabled;
        }
    }
}
