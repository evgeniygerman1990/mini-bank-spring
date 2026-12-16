package german.dev.config;

import german.dev.validation.MoneyLimits;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

@ConfigurationProperties(BankProperties.PREFIX)
@Validated
public record BankProperties(
        @Valid @DefaultValue Transfer transfer,
        @Valid @DefaultValue Audit audit
) {

    static final String PREFIX = "bank";

    public record Transfer(
            @NotNull(message = "Максимальная сумма перевода должна быть задана")
            @Positive(message = "Максимальная сумма перевода должна быть положительной")
            @DecimalMax(
                    value = MoneyLimits.UPPER_BOUND_EXCLUSIVE_VALUE,
                    inclusive = false,
                    message = "Максимальная сумма перевода превышает допустимый предел"
            )
            BigDecimal maxAmount,

            @DefaultValue("true")
            boolean allowSameCurrencyOnly
    ) {
    }

    public record Audit(
            @DefaultValue("false") boolean enabled
    ) {
    }
}
