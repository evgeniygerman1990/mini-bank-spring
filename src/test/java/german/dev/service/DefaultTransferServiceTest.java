package german.dev.service;

import german.dev.config.BankProperties;
import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Client;
import german.dev.domain.Currency;
import german.dev.event.TransferFailedEvent;
import german.dev.exception.AccountBlockedException;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidTransferException;
import german.dev.exception.NotEnoughMoneyException;
import german.dev.exception.SameAccountTransferException;
import german.dev.repository.AccountRepository;
import german.dev.repository.TransferRepository;
import german.dev.domain.Transfer;
import german.dev.domain.TransferStatus;
import german.dev.event.TransferSucceededEvent;
import org.mockito.InOrder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.inOrder;

@ExtendWith(MockitoExtension.class)
class DefaultTransferServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private DefaultTransferService transferService;

    @BeforeEach
    void setUp() {
        BankProperties bankProperties = new BankProperties(
                new BankProperties.Transfer(
                        new BigDecimal("1000000"), true
                ),
                new BankProperties.Audit(true)
        );

        transferService = new DefaultTransferService(
                accountRepository,
                transferRepository,
                bankProperties,
                eventPublisher
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "0",
            "-100",
            "100.001",
            "1000000.01"
    })
    void shouldRejectInvalidAmount(String value) {
        BigDecimal amount = value == null ? null : new BigDecimal(value);

        var exception = assertThrows(InvalidTransferException.class, () ->
                transferService.transfer("001", "002", amount, null));

        verifyRejectedTransfer("001", "002", amount, exception.getMessage());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " "})
    void shouldRejectInvalidSenderAccountNumber(String accountNumber) {
        var exception = assertThrows(InvalidTransferException.class, () ->
                transferService.transfer(
                        accountNumber, "002", BigDecimal.ONE, null
                ));

        verifyRejectedTransfer(
                accountNumber, "002", BigDecimal.ONE, exception.getMessage()
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " "})
    void shouldRejectInvalidReceiverAccountNumber(String accountNumber) {
        var exception = assertThrows(InvalidTransferException.class, () ->
                transferService.transfer(
                        "001", accountNumber, BigDecimal.ONE, null
                ));

        verifyRejectedTransfer(
                "001", accountNumber, BigDecimal.ONE, exception.getMessage()
        );
    }

    @Test
    void shouldRejectTooLongComment() {
        String comment = "a".repeat(256);

        var exception = assertThrows(InvalidTransferException.class, () ->
                transferService.transfer(
                        "001", "002", BigDecimal.ONE, comment
                ));

        verifyRejectedTransfer(
                "001", "002", BigDecimal.ONE, exception.getMessage()
        );
    }

    @Test
    void shouldRejectTransferToSameAccount() {
        assertThrows(SameAccountTransferException.class, () ->
                transferService.transfer(
                        "001", "001", BigDecimal.ONE, null
                ));

        verifyNoInteractions(accountRepository, transferRepository);
        verify(eventPublisher).publishEvent(any(TransferFailedEvent.class));
        verifyNoMoreInteractions(eventPublisher);
    }

    private void verifyRejectedTransfer(
            String fromAccountNumber,
            String toAccountNumber,
            BigDecimal amount,
            String reason
    ) {
        verifyNoInteractions(accountRepository, transferRepository);

        ArgumentCaptor<TransferFailedEvent> captor =
                ArgumentCaptor.forClass(TransferFailedEvent.class);

        verify(eventPublisher).publishEvent(captor.capture());

        assertThat(captor.getValue())
                .usingRecursiveComparison()
                .isEqualTo(new TransferFailedEvent(
                        fromAccountNumber,
                        toAccountNumber,
                        amount,
                        reason
                ));

        verifyNoMoreInteractions(eventPublisher);
    }

    private Account createAccount(
            Long id,
            String number,
            Currency currency,
            AccountStatus status,
            String balance
    ) {
        return Account.fromDatabaseBuilder()
                .id(id)
                .accountNumber(number)
                .currency(currency)
                .status(status)
                .balance(new BigDecimal(balance))
                .client(new Client("Test Client", "999999"))
                .build();
    }

    private void mockAccounts(Account fromAccount, Account toAccount) {
        when(accountRepository.findByAccountNumberForUpdate(
                fromAccount.getAccountNumber()
        )).thenReturn(Optional.of(fromAccount));

        when(accountRepository.findByAccountNumberForUpdate(
                toAccount.getAccountNumber()
        )).thenReturn(Optional.of(toAccount));
    }

    private void verifyNoTransferChanges() {
        verify(accountRepository, never()).updateBalance(any(), any());
        verifyNoInteractions(transferRepository);
        verify(eventPublisher).publishEvent(any(TransferFailedEvent.class));
        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void shouldRejectMissingSecondAccount() {
        Account fromAccount = createAccount(
                1L, "001", Currency.RUB, AccountStatus.ACTIVE, "1000"
        );

        when(accountRepository.findByAccountNumberForUpdate("001"))
                .thenReturn(Optional.of(fromAccount));

        when(accountRepository.findByAccountNumberForUpdate("002"))
                .thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () ->
                transferService.transfer("001", "002", BigDecimal.ONE, null));

        verifyNoTransferChanges();
    }

    @Test
    void shouldRejectMissingFirstAccount() {
        when(accountRepository.findByAccountNumberForUpdate("001"))
                .thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () ->
                transferService.transfer("001", "002", BigDecimal.ONE, null));

        verify(accountRepository, never())
                .findByAccountNumberForUpdate("002");

        verifyNoTransferChanges();
    }

    private static Stream<Arguments> invalidAccountStatuses() {
        return Stream.of(
                Arguments.of(
                        AccountStatus.BLOCKED,
                        AccountStatus.ACTIVE,
                        AccountBlockedException.class
                ),
                Arguments.of(
                        AccountStatus.CLOSED,
                        AccountStatus.ACTIVE,
                        InvalidTransferException.class
                ),
                Arguments.of(
                        AccountStatus.ACTIVE,
                        AccountStatus.BLOCKED,
                        AccountBlockedException.class
                ),
                Arguments.of(
                        AccountStatus.ACTIVE,
                        AccountStatus.CLOSED,
                        InvalidTransferException.class
                )
        );
    }

    @ParameterizedTest
    @MethodSource("invalidAccountStatuses")
    void shouldRejectInactiveAccount(
            AccountStatus fromStatus,
            AccountStatus toStatus,
            Class<? extends RuntimeException> expectedException
    ) {
        Account fromAccount = createAccount(
                1L, "001", Currency.RUB, fromStatus, "1000"
        );

        Account toAccount = createAccount(
                2L, "002", Currency.RUB, toStatus, "1000"
        );

        mockAccounts(fromAccount, toAccount);

        assertThrowsExactly(expectedException, () ->
                transferService.transfer("001", "002", BigDecimal.ONE, null));

        verifyNoTransferChanges();
    }

    @Test
    void shouldRejectTransferBetweenDifferentCurrencies() {
        Account fromAccount = createAccount(
                1L, "001", Currency.RUB, AccountStatus.ACTIVE, "1000"
        );

        Account toAccount = createAccount(
                2L, "002", Currency.USD, AccountStatus.ACTIVE, "1000"
        );

        mockAccounts(fromAccount, toAccount);

        assertThrows(InvalidTransferException.class, () ->
                transferService.transfer("001", "002", BigDecimal.ONE, null));

        verifyNoTransferChanges();
    }

    @Test
    void shouldRejectTransferWhenBalanceIsInsufficient() {
        Account fromAccount = createAccount(
                1L, "001", Currency.RUB, AccountStatus.ACTIVE, "99.99"
        );

        Account toAccount = createAccount(
                2L, "002", Currency.RUB, AccountStatus.ACTIVE, "1000"
        );

        mockAccounts(fromAccount, toAccount);

        assertThrows(NotEnoughMoneyException.class, () ->
                transferService.transfer(
                        "001", "002", new BigDecimal("100.00"), null
                ));

        verifyNoTransferChanges();
    }

    private void mockSuccessfulSave() {
        when(transferRepository.save(any(Transfer.class)))
                .thenAnswer(invocation -> {
                    Transfer transfer = invocation.getArgument(0);
                    transfer.assignGeneratedId(10L);
                    return transfer;
                });
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldPerformTransferWithCorrectLockOrder(boolean reverse) {
        Account firstAccount = createAccount(
                1L, "001", Currency.RUB, AccountStatus.ACTIVE, "1000.00"
        );

        Account secondAccount = createAccount(
                2L, "002", Currency.RUB, AccountStatus.ACTIVE, "500.00"
        );

        mockAccounts(firstAccount, secondAccount);
        mockSuccessfulSave();

        Account fromAccount = reverse ? secondAccount : firstAccount;
        Account toAccount = reverse ? firstAccount : secondAccount;

        BigDecimal amount = new BigDecimal("100.00");

        transferService.transfer(
                fromAccount.getAccountNumber(),
                toAccount.getAccountNumber(),
                amount,
                "Тестовый перевод"
        );

        InOrder order = inOrder(
                accountRepository,
                transferRepository,
                eventPublisher
        );

        order.verify(accountRepository)
                .findByAccountNumberForUpdate("001");

        order.verify(accountRepository)
                .findByAccountNumberForUpdate("002");

        order.verify(accountRepository).updateBalance(
                fromAccount.getId(),
                new BigDecimal(reverse ? "400.00" : "900.00")
        );

        order.verify(accountRepository).updateBalance(
                toAccount.getId(),
                new BigDecimal(reverse ? "1100.00" : "600.00")
        );

        ArgumentCaptor<Transfer> transferCaptor =
                ArgumentCaptor.forClass(Transfer.class);

        order.verify(transferRepository).save(transferCaptor.capture());

        Transfer savedTransfer = transferCaptor.getValue();

        assertEquals(10L, savedTransfer.getId());
        assertEquals(TransferStatus.SUCCESS, savedTransfer.getStatus());
        assertEquals(amount, savedTransfer.getAmount());
        assertEquals("Тестовый перевод", savedTransfer.getComment());
        assertSame(fromAccount, savedTransfer.getFromAccount());
        assertSame(toAccount, savedTransfer.getToAccount());

        ArgumentCaptor<TransferSucceededEvent> eventCaptor =
                ArgumentCaptor.forClass(TransferSucceededEvent.class);

        order.verify(eventPublisher).publishEvent(eventCaptor.capture());

        assertThat(eventCaptor.getValue())
                .usingRecursiveComparison()
                .isEqualTo(new TransferSucceededEvent(
                        10L,
                        fromAccount.getId(),
                        toAccount.getId(),
                        fromAccount.getAccountNumber(),
                        amount
                ));

        verifyNoMoreInteractions(
                accountRepository, transferRepository, eventPublisher
        );
    }

    @Test
    void shouldTransferEntireBalanceAtMaximumAllowedAmount() {
        Account fromAccount = createAccount(
                1L, "001", Currency.RUB, AccountStatus.ACTIVE, "1000000.00"
        );

        Account toAccount = createAccount(
                2L, "002", Currency.RUB, AccountStatus.ACTIVE, "0.00"
        );

        mockAccounts(fromAccount, toAccount);
        mockSuccessfulSave();

        transferService.transfer(
                "001",
                "002",
                new BigDecimal("1000000.00"),
                "😀".repeat(255)
        );

        verify(accountRepository).updateBalance(
                1L, new BigDecimal("0.00")
        );

        verify(accountRepository).updateBalance(
                2L, new BigDecimal("1000000.00")
        );

        verify(transferRepository).save(any(Transfer.class));
        verify(eventPublisher).publishEvent(any(TransferSucceededEvent.class));
    }

    @Test
    void shouldAllowDifferentCurrenciesWhenRestrictionIsDisabled() {
        BankProperties bankProperties = new BankProperties(
                new BankProperties.Transfer(
                        new BigDecimal("1000000"), false
                ),
                new BankProperties.Audit(true)
        );

        transferService = new DefaultTransferService(
                accountRepository,
                transferRepository,
                bankProperties,
                eventPublisher
        );

        Account fromAccount = createAccount(
                1L, "001", Currency.RUB, AccountStatus.ACTIVE, "1000"
        );

        Account toAccount = createAccount(
                2L, "002", Currency.USD, AccountStatus.ACTIVE, "500"
        );

        mockAccounts(fromAccount, toAccount);
        mockSuccessfulSave();

        transferService.transfer(
                "001", "002", new BigDecimal("100"), null
        );

        verify(accountRepository).updateBalance(1L, new BigDecimal("900"));
        verify(accountRepository).updateBalance(2L, new BigDecimal("600"));
        verify(transferRepository).save(any(Transfer.class));
        verify(eventPublisher).publishEvent(any(TransferSucceededEvent.class));
    }

    @Test
    void shouldPublishFailedEventWhenSavingTransferFails() {
        Account fromAccount = createAccount(
                1L, "001", Currency.RUB, AccountStatus.ACTIVE, "1000"
        );

        Account toAccount = createAccount(
                2L, "002", Currency.RUB, AccountStatus.ACTIVE, "500"
        );

        mockAccounts(fromAccount, toAccount);

        var failure = new IllegalStateException("Database error");

        when(transferRepository.save(any(Transfer.class)))
                .thenThrow(failure);

        var exception = assertThrows(IllegalStateException.class, () ->
                transferService.transfer(
                        "001", "002", BigDecimal.ONE, null
                ));

        assertSame(failure, exception);

        ArgumentCaptor<TransferFailedEvent> captor =
                ArgumentCaptor.forClass(TransferFailedEvent.class);

        verify(eventPublisher).publishEvent(captor.capture());

        assertThat(captor.getValue())
                .usingRecursiveComparison()
                .isEqualTo(new TransferFailedEvent(
                        "001",
                        "002",
                        BigDecimal.ONE,
                        "Техническая ошибка при переводе"
                ));

        verifyNoMoreInteractions(eventPublisher);
    }
}