package german.dev.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountBalanceValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "100.00",
            "0",
            "100.000",
            "99999999999999999.99"
    })
    void shouldAcceptValidBalance(String balance) {
        assertDoesNotThrow(() ->
                AccountBalanceValidator.validateForUpdate(
                        1L, new BigDecimal(balance)
                )
        );
    }

    @Test
    void shouldRejectNullAccountId() {
        assertThrows(IllegalArgumentException.class, () ->
                AccountBalanceValidator.validateForUpdate(
                        null, new BigDecimal("100.00")
                )
        );
    }

    @Test
    void shouldRejectNullBalance() {
        assertThrows(IllegalArgumentException.class, () ->
                AccountBalanceValidator.validateForUpdate(1L, null)
        );
    }

    @Test
    void shouldRejectNegativeBalance() {
        assertThrows(IllegalArgumentException.class, () ->
                AccountBalanceValidator.validateForUpdate(
                        1L, new BigDecimal("-0.01")
                )
        );
    }

    @Test
    void shouldRejectBalanceWithExcessiveScale() {
        assertThrows(IllegalArgumentException.class, () ->
                AccountBalanceValidator.validateForUpdate(
                        1L, new BigDecimal("100.001")
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "100000000000000000",
            "100000000000000000.01"
    })
    void shouldRejectBalanceAtOrAboveUpperBound(String balance) {
        assertThrows(IllegalArgumentException.class, () ->
                AccountBalanceValidator.validateForUpdate(
                        1L, new BigDecimal(balance)
                )
        );
    }
}