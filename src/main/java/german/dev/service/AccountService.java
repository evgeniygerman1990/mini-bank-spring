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

    public List<Account> findActiveAccounts() {
        return accountRepository.findActiveAccounts();
    }

    public List<Account> findBlockedAccounts() {
        return accountRepository.findBlockedAccounts();
    }

    public List<Account> findAllByClientId(Long clientId) {
        return accountRepository.findAllByClientId(clientId);
    }

    public List<Account> findAccountsByCurrency(Currency currency) {
        return accountRepository.findAccountsByCurrency(currency.name());
    }

    public List<Account> findAccountsWithBalanceGreaterThan(BigDecimal minBalance) {
        return accountRepository.findAccountsWithBalanceGreaterThan(minBalance);
    }

    public Account findByAccountNumber(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Счёт не найден"));
    }
}
