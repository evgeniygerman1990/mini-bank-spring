package german.dev.mapper;

import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Client;
import german.dev.domain.Currency;
import german.dev.dto.AccountResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AccountMapperTest {

    private final AccountMapper accountMapper = new AccountMapper();

    private final Client client = Client.fromDatabaseBuilder()
            .id(1L)
            .fullName("Test Client")
            .phone("123456789")
            .createdAt(Instant.parse("2025-01-01T10:00:00Z"))
            .build();

    @Test
    void shouldMapActiveAccount() {
        Account account = Account.fromDatabaseBuilder()
                .id(2L)
                .client(client)
                .accountNumber("002")
                .currency(Currency.RUB)
                .balance(new BigDecimal("1500.50"))
                .status(AccountStatus.ACTIVE)
                .openedAt(Instant.parse("2025-03-12T14:30:00Z"))
                .build();

        AccountResponse result = accountMapper.toResponse(account);

        AccountResponse expected = new AccountResponse(
                2L,
                1L,
                "Test Client",
                "002",
                "RUB",
                new BigDecimal("1500.50"),
                AccountStatus.ACTIVE,
                LocalDateTime.of(2025, 3, 12, 14, 30),
                null
        );

        assertEquals(expected, result);
    }

    @Test
    void shouldMapClosedAccount() {
        Account account = Account.fromDatabaseBuilder()
                .id(2L)
                .client(client)
                .accountNumber("002")
                .currency(Currency.RUB)
                .balance(BigDecimal.ZERO)
                .status(AccountStatus.CLOSED)
                .openedAt(Instant.parse("2025-03-12T14:30:00Z"))
                .closedAt(Instant.parse("2026-01-15T09:45:00Z"))
                .build();

        AccountResponse result = accountMapper.toResponse(account);

        assertEquals(AccountStatus.CLOSED, result.status());
        assertEquals(
                LocalDateTime.of(2026, 1, 15, 9, 45),
                result.closedAt()
        );
    }

    @Test
    void shouldMapAccountWithoutGeneratedFields() {
        Account account = new Account(
                "003", Currency.RUB, client
        );

        AccountResponse result = accountMapper.toResponse(account);

        assertNull(result.id());
        assertNull(result.openedAt());
        assertNull(result.closedAt());
        assertEquals("003", result.accountNumber());
        assertEquals(BigDecimal.ZERO, result.balance());
        assertEquals(AccountStatus.ACTIVE, result.status());
    }
}