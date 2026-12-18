package german.dev.service;

import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Currency;
import german.dev.event.AccountStatusChangedEvent;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidAccountStatusTransitionException;
import german.dev.repository.AccountRepository;
import german.dev.repository.dto.AccountStatusUpdateResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private Account account;

    @InjectMocks
    private AccountService accountService;

    @Test
    void shouldFindAccountById() {
        when(accountRepository.findById(1L))
                .thenReturn(Optional.of(account));

        assertSame(account, accountService.findById(1L));

        verify(accountRepository).findById(1L);
    }

    @Test
    void shouldRejectMissingAccountById() {
        when(accountRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () ->
                accountService.findById(1L));
    }

    @Test
    void shouldFindAccountByNumber() {
        when(accountRepository.findByAccountNumber("001"))
                .thenReturn(Optional.of(account));

        assertSame(account, accountService.findByAccountNumber("001"));
    }

    @Test
    void shouldRejectMissingAccountByNumber() {
        when(accountRepository.findByAccountNumber("001"))
                .thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () ->
                accountService.findByAccountNumber("001"));
    }

    @Test
    void shouldPublishEventWhenStatusChanges() {
        when(accountRepository.updateStatus(1L, AccountStatus.BLOCKED))
                .thenReturn(new AccountStatusUpdateResult(
                        "001", AccountStatus.ACTIVE
                ));

        accountService.updateStatus(1L, AccountStatus.BLOCKED);

        ArgumentCaptor<AccountStatusChangedEvent> captor =
                ArgumentCaptor.forClass(AccountStatusChangedEvent.class);

        verify(eventPublisher).publishEvent(captor.capture());

        assertThat(captor.getValue())
                .usingRecursiveComparison()
                .isEqualTo(new AccountStatusChangedEvent(
                        1L,
                        "001",
                        AccountStatus.ACTIVE,
                        AccountStatus.BLOCKED
                ));
    }

    @Test
    void shouldNotPublishEventWhenStatusIsUnchanged() {
        when(accountRepository.updateStatus(1L, AccountStatus.ACTIVE))
                .thenReturn(new AccountStatusUpdateResult(
                        "001", AccountStatus.ACTIVE
                ));

        accountService.updateStatus(1L, AccountStatus.ACTIVE);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldNotPublishEventWhenStatusUpdateFails() {
        when(accountRepository.updateStatus(1L, AccountStatus.CLOSED))
                .thenThrow(new InvalidAccountStatusTransitionException(
                        "Баланс должен быть равен 0"
                ));

        assertThrows(InvalidAccountStatusTransitionException.class, () ->
                accountService.updateStatus(1L, AccountStatus.CLOSED));

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldFindActiveAccounts() {
        when(accountRepository.findActiveAccounts())
                .thenReturn(List.of(account));

        assertEquals(List.of(account), accountService.findActiveAccounts());
    }

    @Test
    void shouldFindBlockedAccounts() {
        when(accountRepository.findBlockedAccounts())
                .thenReturn(List.of(account));

        assertEquals(List.of(account), accountService.findBlockedAccounts());
    }

    @Test
    void shouldFindAccountsByClientId() {
        when(accountRepository.findAllByClientId(1L))
                .thenReturn(List.of(account));

        assertEquals(List.of(account), accountService.findAllByClientId(1L));
    }

    @Test
    void shouldFindAccountsByCurrency() {
        when(accountRepository.findAccountsByCurrency("RUB"))
                .thenReturn(List.of(account));

        assertEquals(
                List.of(account),
                accountService.findAccountsByCurrency(Currency.RUB)
        );

        verify(accountRepository).findAccountsByCurrency("RUB");
    }

    @Test
    void shouldFindAccountsWithBalanceGreaterThan() {
        BigDecimal minBalance = new BigDecimal("100000");

        when(accountRepository.findAccountsWithBalanceGreaterThan(minBalance))
                .thenReturn(List.of(account));

        assertEquals(
                List.of(account),
                accountService.findAccountsWithBalanceGreaterThan(minBalance)
        );
    }
}