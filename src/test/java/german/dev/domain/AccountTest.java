package german.dev.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountTest {

    private Client client;

    @BeforeEach
    void setUp() {
        client = Client.fromDatabaseBuilder()
                .id(1L)
                .fullName("Test Client")
                .phone("999999")
                .createdAt(Instant.parse("2025-01-01T10:00:00Z"))
                .build();
    }

    @Test
    void shouldCreateActiveAccountWithZeroBalance() {
        Account account = new Account("001", Currency.RUB, client);

        assertNull(account.getId());
        assertEquals("001", account.getAccountNumber());
        assertEquals(Currency.RUB, account.getCurrency());
        assertEquals(BigDecimal.ZERO, account.getBalance());
        assertEquals(AccountStatus.ACTIVE, account.getStatus());
        assertSame(client, account.getClient());
        assertNull(account.getOpenedAt());
        assertNull(account.getClosedAt());
    }

    @Test
    void shouldProtectTransferCollectionsFromModification() {
        Account account = new Account("001", Currency.RUB, client);
        Account anotherAccount = new Account("002", Currency.RUB, client);

        Transfer transfer = new Transfer(
                account, anotherAccount, BigDecimal.ONE, null
        );

        assertTrue(account.getTransfersFrom().isEmpty());
        assertTrue(account.getTransfersTo().isEmpty());

        assertThrows(UnsupportedOperationException.class, () ->
                account.getTransfersFrom().add(transfer));

        assertThrows(UnsupportedOperationException.class, () ->
                account.getTransfersTo().add(transfer));
    }

    @ParameterizedTest
    @EnumSource(value = AccountStatus.class, names = {"ACTIVE", "BLOCKED"})
    void shouldCloseAccountWithZeroBalance(AccountStatus status) {
        Account account = Account.fromDatabaseBuilder()
                .id(1L)
                .accountNumber("001")
                .currency(Currency.RUB)
                .balance(BigDecimal.ZERO)
                .status(status)
                .client(client)
                .build();

        account.closeAccount();

        assertEquals(AccountStatus.CLOSED, account.getStatus());
        assertNotNull(account.getClosedAt());
    }

    @Test
    void shouldRejectClosingAccountWithNonZeroBalance() {
        Account account = Account.fromDatabaseBuilder()
                .id(1L)
                .accountNumber("001")
                .currency(Currency.RUB)
                .balance(new BigDecimal("100.00"))
                .status(AccountStatus.ACTIVE)
                .client(client)
                .build();

        assertThrows(IllegalStateException.class, account::closeAccount);

        assertEquals(AccountStatus.ACTIVE, account.getStatus());
        assertNull(account.getClosedAt());
    }

    @Test
    void shouldPreserveClosingDateOfAlreadyClosedAccount() {
        Instant closedAt = Instant.parse("2026-12-18T10:00:00Z");

        Account account = Account.fromDatabaseBuilder()
                .id(1L)
                .accountNumber("001")
                .currency(Currency.RUB)
                .balance(BigDecimal.ZERO)
                .status(AccountStatus.CLOSED)
                .closedAt(closedAt)
                .client(client)
                .build();

        account.closeAccount();

        assertEquals(AccountStatus.CLOSED, account.getStatus());
        assertEquals(closedAt, account.getClosedAt());
    }

    @Test
    void shouldRestoreAccountFromDatabase() {
        Instant openedAt = Instant.parse("2025-01-01T10:00:00Z");

        Account account = Account.fromDatabaseBuilder()
                .id(1L)
                .accountNumber("001")
                .currency(Currency.RUB)
                .balance(new BigDecimal("500.00"))
                .status(AccountStatus.BLOCKED)
                .openedAt(openedAt)
                .client(client)
                .build();

        assertEquals(1L, account.getId());
        assertEquals("001", account.getAccountNumber());
        assertEquals(Currency.RUB, account.getCurrency());
        assertEquals(new BigDecimal("500.00"), account.getBalance());
        assertEquals(AccountStatus.BLOCKED, account.getStatus());
        assertEquals(openedAt, account.getOpenedAt());
        assertNull(account.getClosedAt());
        assertSame(client, account.getClient());
    }
}