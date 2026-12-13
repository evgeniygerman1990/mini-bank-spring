package german.dev.repository;

import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.repository.dto.AccountStatusUpdateResult;
import german.dev.repository.dto.ClientBalanceSummary;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface AccountRepository {
    Optional<Account> findById(Long id);
    Optional<Account> findByAccountNumber(String accountNumber);
    List<Account> findAllByClientId(Long clientId);
    List<Account> findActiveAccounts();
    List<Account> findAccountsWithBalanceGreaterThan(BigDecimal amount);
    List<Account> findAccountsByCurrency(String currency);
    List<Account> findBlockedAccounts();
    void updateBalance(Long accountId, BigDecimal newBalance);
    AccountStatusUpdateResult updateStatus(Long accountId, AccountStatus status);

    /**
     * Finds an account and locks its row for writing until the current transaction ends.
     *
     * @throws IllegalArgumentException if the account number is null or blank
     * @throws IllegalStateException if there is no active transaction
     */
    Optional<Account> findByAccountNumberForUpdate(String accountNumber);
    List<ClientBalanceSummary> getClientBalanceSummary();
    List<ClientBalanceSummary> findRichClients(BigDecimal minTotalBalance);
    List<Account> findAccountsWithTransfers();
}
