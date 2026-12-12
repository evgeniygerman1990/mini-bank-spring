package german.dev.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import java.math.BigDecimal;

@Getter
@ConfigurationProperties(BankProperties.PREFIX)
public class BankProperties {

    static final String PREFIX = "bank";
    private final Transfer transfer = new Transfer();
    private final Audit audit = new Audit();

    @Setter
    @Getter
    public static class Transfer {
        private BigDecimal maxAmount;
        private boolean allowSameCurrencyOnly = true;
    }

    @Setter
    @Getter
    public static class Audit {
        private boolean enabled;
    }
}
