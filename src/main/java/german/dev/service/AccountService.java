package german.dev.service;

import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Currency;
import german.dev.event.AccountStatusChangedEvent;
import german.dev.exception.AccountNotFoundException;
import german.dev.repository.AccountRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final ApplicationEventPublisher eventPublisher;

    public AccountService(AccountRepository accountRepository, ApplicationEventPublisher eventPublisher) {
        this.accountRepository = accountRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public Account findById(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Счёт не найден"));
    }

    @Transactional
    public void updateStatus(Long id, AccountStatus status) {
        log.debug("Попытка изменить статус счёта на {}", status);
        var result = accountRepository.updateStatus(id, status);
        if (result.previousStatus() != status) {
            eventPublisher.publishEvent(new AccountStatusChangedEvent(
                    id, result.accountNumber(), result.previousStatus(), status));
        }
    }

    @Transactional(readOnly = true)
    public List<Account> findActiveAccounts() {
        return accountRepository.findActiveAccounts();
    }

    @Transactional(readOnly = true)
    public List<Account> findBlockedAccounts() {
        return accountRepository.findBlockedAccounts();
    }

    @Transactional(readOnly = true)
    public List<Account> findAllByClientId(Long clientId) {
        return accountRepository.findAllByClientId(clientId);
    }

    @Transactional(readOnly = true)
    public List<Account> findAccountsByCurrency(Currency currency) {
        return accountRepository.findAccountsByCurrency(currency.name());
    }

    @Transactional(readOnly = true)
    public List<Account> findAccountsWithBalanceGreaterThan(BigDecimal minBalance) {
        return accountRepository.findAccountsWithBalanceGreaterThan(minBalance);
    }

    @Transactional(readOnly = true)
    public Account findByAccountNumber(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Счёт не найден"));
    }
}
