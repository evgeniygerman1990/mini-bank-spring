package german.dev.domain;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransferTest {

    private Account fromAccount;
    private Account toAccount;
    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    private Transfer createTransfer() {
        return new Transfer(
                fromAccount,
                toAccount,
                new BigDecimal("100.00"),
                "Тестовый перевод"
        );
    }

    @BeforeAll
    static void initValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }


    @BeforeEach
    void setUp() {
        fromAccount = createAccount(1L, "001");
        toAccount = createAccount(2L, "002");
    }

    private Account createAccount(Long id, String accountNumber) {
        Client client = Client.fromDatabaseBuilder()
                .id(1L)
                .fullName("Test Client")
                .phone("999999")
                .createdAt(Instant.parse("2025-01-01T10:00:00Z"))
                .build();

        return Account.fromDatabaseBuilder()
                .id(id)
                .accountNumber(accountNumber)
                .currency(Currency.RUB)
                .balance(new BigDecimal("1000.00"))
                .status(AccountStatus.ACTIVE)
                .openedAt(Instant.parse("2025-01-01T10:00:00Z"))
                .client(client)
                .build();
    }

    @Test
    void shouldCreateTransferWithCreatedStatus() {
        Transfer transfer = createTransfer();

        assertNull(transfer.getId());
        assertNull(transfer.getCreatedAt());
        assertEquals(TransferStatus.CREATED, transfer.getStatus());
        assertEquals(new BigDecimal("100.00"), transfer.getAmount());
        assertEquals("Тестовый перевод", transfer.getComment());
        assertSame(fromAccount, transfer.getFromAccount());
        assertSame(toAccount, transfer.getToAccount());
    }

    @Test
    void shouldRejectNullRequiredFields() {
        assertThrows(IllegalArgumentException.class, () ->
                new Transfer(null, toAccount, BigDecimal.ONE, null));

        assertThrows(IllegalArgumentException.class, () ->
                new Transfer(fromAccount, null, BigDecimal.ONE, null));

        assertThrows(IllegalArgumentException.class, () ->
                new Transfer(fromAccount, toAccount, null, null));
    }

    @Test
    void shouldRejectTransferToSameAccount() {
        assertThrows(IllegalArgumentException.class, () ->
                new Transfer(fromAccount, fromAccount, BigDecimal.ONE, null));
    }

    @Test
    void shouldRejectAccountsWithSameId() {
        Account anotherAccount = createAccount(1L, "003");

        assertThrows(IllegalArgumentException.class, () ->
                new Transfer(fromAccount, anotherAccount, BigDecimal.ONE, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-100.00"})
    void shouldRejectNonPositiveAmount(String amount) {
        assertThrows(IllegalArgumentException.class, () ->
                new Transfer(fromAccount, toAccount, new BigDecimal(amount), null));
    }

    @Test
    void shouldMarkTransferSuccessful() {
        Transfer transfer = createTransfer();

        transfer.markSuccess();

        assertEquals(TransferStatus.SUCCESS, transfer.getStatus());
    }

    @Test
    void shouldMarkTransferFailed() {
        Transfer transfer = createTransfer();

        transfer.markFailed();

        assertEquals(TransferStatus.FAILED, transfer.getStatus());
    }

    @Test
    void shouldRejectSuccessAfterFailure() {
        Transfer transfer = createTransfer();
        transfer.markFailed();

        assertThrows(IllegalStateException.class, transfer::markSuccess);
        assertEquals(TransferStatus.FAILED, transfer.getStatus());
    }

    @Test
    void shouldRejectFailureAfterSuccess() {
        Transfer transfer = createTransfer();
        transfer.markSuccess();

        assertThrows(IllegalStateException.class, transfer::markFailed);
        assertEquals(TransferStatus.SUCCESS, transfer.getStatus());
    }

    @Test
    void shouldKeepSuccessfulStatusOnRepeatedCall() {
        Transfer transfer = createTransfer();

        transfer.markSuccess();
        transfer.markSuccess();

        assertEquals(TransferStatus.SUCCESS, transfer.getStatus());
    }

    @Test
    void shouldKeepFailedStatusOnRepeatedCall() {
        Transfer transfer = createTransfer();

        transfer.markFailed();
        transfer.markFailed();

        assertEquals(TransferStatus.FAILED, transfer.getStatus());
    }

    @Test
    void shouldAssignGeneratedId() {
        Transfer transfer = createTransfer();

        transfer.assignGeneratedId(10L);

        assertEquals(10L, transfer.getId());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void shouldRejectInvalidGeneratedId(Long id) {
        Transfer transfer = createTransfer();

        assertThrows(IllegalArgumentException.class, () ->
                transfer.assignGeneratedId(id));
    }

    @Test
    void shouldRejectRepeatedIdAssignment() {
        Transfer transfer = createTransfer();
        transfer.assignGeneratedId(10L);

        assertThrows(IllegalStateException.class, () ->
                transfer.assignGeneratedId(20L));

        assertEquals(10L, transfer.getId());
    }

    @Test
    void shouldAssignCreatedAt() {
        Transfer transfer = createTransfer();
        Instant timestamp = Instant.parse("2026-12-18T10:00:00Z");

        transfer.assignCreatedAt(timestamp);

        assertEquals(timestamp, transfer.getCreatedAt());
    }

    @Test
    void shouldRejectNullCreatedAt() {
        Transfer transfer = createTransfer();

        assertThrows(IllegalArgumentException.class, () ->
                transfer.assignCreatedAt(null));
    }

    @Test
    void shouldRejectRepeatedCreatedAtAssignment() {
        Transfer transfer = createTransfer();
        Instant timestamp = Instant.parse("2026-12-18T10:00:00Z");

        transfer.assignCreatedAt(timestamp);

        assertThrows(IllegalStateException.class, () ->
                transfer.assignCreatedAt(timestamp.plusSeconds(10)));

        assertEquals(timestamp, transfer.getCreatedAt());
    }

    @Test
    void shouldRestoreTransferFromDatabase() {
        Instant timestamp = Instant.parse("2026-12-18T10:00:00Z");

        Transfer transfer = Transfer.fromDatabaseBuilder()
                .id(10L)
                .fromAccount(fromAccount)
                .toAccount(toAccount)
                .amount(BigDecimal.ONE)
                .status(TransferStatus.SUCCESS)
                .comment("Тест")
                .createdAt(timestamp)
                .build();

        assertEquals(10L, transfer.getId());
        assertEquals(TransferStatus.SUCCESS, transfer.getStatus());
        assertEquals(timestamp, transfer.getCreatedAt());
        assertEquals(BigDecimal.ONE, transfer.getAmount());
        assertEquals("Тест", transfer.getComment());
        assertSame(fromAccount, transfer.getFromAccount());
        assertSame(toAccount, transfer.getToAccount());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "100.00",
            "100.000",
            "99999999999999999.99"
    })

    @Test
    void shouldRejectAmountWithExcessiveScale() {
        Transfer transfer = new Transfer(
                fromAccount, toAccount, new BigDecimal("100.001"), null
        );

        assertEquals(Set.of("amountScaleValid"), violationFields(transfer));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "100000000000000000",
            "100000000000000000.01"
    })

    void shouldRejectAmountAtOrAboveUpperBound(String amount) {
        Transfer transfer = new Transfer(
                fromAccount, toAccount, new BigDecimal(amount), null
        );

        assertEquals(Set.of("amount"), violationFields(transfer));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void shouldRejectNonPositiveAmountByBeanValidation(String amount) {
        assertFalse(validator.validateValue(
                Transfer.class, "amount", new BigDecimal(amount)
        ).isEmpty());
    }

    @Test
    void shouldRejectTransferWithMissingRequiredFields() {
        Transfer transfer = new Transfer();

        assertEquals(
                Set.of("fromAccount", "toAccount", "amount", "status"),
                violationFields(transfer)
        );
    }

    void shouldPassBeanValidationWithValidAmount(String amount) {
        Transfer transfer = new Transfer(
                fromAccount, toAccount, new BigDecimal(amount), null
        );

        assertEquals(Set.of(), violationFields(transfer));
    }

    private Set<String> violationFields(Transfer transfer) {
        return validator.validate(transfer).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}