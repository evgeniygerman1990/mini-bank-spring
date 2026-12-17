package german.dev.config;

import jakarta.validation.Valid;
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
