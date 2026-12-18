package german.dev.dao.jdbc;

import german.dev.config.PersistenceModes;
import german.dev.dao.jdbc.mapper.AccountRowMapper;
import german.dev.dao.jdbc.mapper.ClientBalanceSummaryRowMapper;
import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidAccountStatusTransitionException;
import german.dev.repository.AccountRepository;
import german.dev.repository.dto.AccountStatusUpdateResult;
import german.dev.repository.dto.ClientBalanceSummary;
import german.dev.util.QueryLoader;
import german.dev.validation.AccountBalanceValidator;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.support.DataAccessUtils;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcOperations;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@Profile(PersistenceModes.JDBC)
public class AccountDao implements AccountRepository {

    private final NamedParameterJdbcOperations namedParameterJdbcOperations;

    private final AccountRowMapper accountRowMapper;
    private final ClientBalanceSummaryRowMapper clientBalanceSummaryRowMapper;

    private final String findByIdSql;
    private final String findByAccountNumberSql;
    private final String findActiveAccountsSql;
    private final String findBlockedAccountsSql;
    private final String findByClientIdSql;
    private final String findByCurrencySql;
    private final String findByMinBalanceSql;
    private final String getClientBalanceSummarySql;
    private final String findRichClientsSql;
    private final String findAccountsWithTransfersSql;
    private final String updateBalanceSql;
    private final String updateStatusSql;
    private final String findByAccountNumberForUpdateSql;

    public AccountDao(NamedParameterJdbcOperations namedParameterJdbcOperations
            , AccountRowMapper accountRowMapper, ClientBalanceSummaryRowMapper clientBalanceSummaryRowMapper, QueryLoader queryLoader) {
        this.namedParameterJdbcOperations = namedParameterJdbcOperations;
        this.accountRowMapper = accountRowMapper;
        this.clientBalanceSummaryRowMapper = clientBalanceSummaryRowMapper;
        this.findByIdSql = queryLoader.load("sql/accounts/find_by_id.sql");
        this.findByAccountNumberSql = queryLoader.load("sql/accounts/find_by_account_number.sql");
        this.findActiveAccountsSql = queryLoader.load("sql/accounts/find_active_accounts.sql");
        this.findBlockedAccountsSql = queryLoader.load("sql/accounts/find_blocked_accounts.sql");
        this.findByClientIdSql = queryLoader.load("sql/accounts/find_by_client_id.sql");
        this.findByCurrencySql = queryLoader.load("sql/accounts/find_by_currency.sql");
        this.findByMinBalanceSql = queryLoader.load("sql/accounts/find_by_min_balance.sql");
        this.getClientBalanceSummarySql = queryLoader.load("sql/accounts/get_client_balance_summary.sql");
        this.findRichClientsSql = queryLoader.load("sql/accounts/find_rich_clients.sql");
        this.findAccountsWithTransfersSql = queryLoader.load("sql/accounts/find_accounts_with_transfers.sql");
        this.updateBalanceSql = queryLoader.load("sql/accounts/update_balance.sql");
        this.updateStatusSql = queryLoader.load("sql/accounts/update_status.sql");
        this.findByAccountNumberForUpdateSql = queryLoader.load("sql/accounts/find_by_account_number_for_update.sql");
    }

    @Override
    public Optional<Account> findById(Long id) {
        List<Account> accounts = namedParameterJdbcOperations.query(findByIdSql, Map.of("id", id), accountRowMapper);
        return DataAccessUtils.optionalResult(accounts);
    }

    @Override
    public Optional<Account> findByAccountNumber(String accountNumber) {
        List<Account> accounts = namedParameterJdbcOperations.query(findByAccountNumberSql, Map.of("accountNumber", accountNumber), accountRowMapper);
        return DataAccessUtils.optionalResult(accounts);
    }

    @Override
    public List<Account> findAllByClientId(Long clientId) {
        return namedParameterJdbcOperations.query(findByClientIdSql, Map.of("clientId", clientId), accountRowMapper);
    }

    @Override
    public List<Account> findActiveAccounts() {
        return namedParameterJdbcOperations.query(findActiveAccountsSql, Map.of(), accountRowMapper);
    }

    @Override
    public List<Account> findAccountsWithBalanceGreaterThan(BigDecimal amount) {
        return namedParameterJdbcOperations.query(findByMinBalanceSql, Map.of("minBalance", amount), accountRowMapper);
    }

    @Override
    public List<Account> findAccountsByCurrency(String currency) {
        return namedParameterJdbcOperations.query(findByCurrencySql, Map.of("currency", currency), accountRowMapper);
    }

    @Override
    public List<Account> findBlockedAccounts() {
        return namedParameterJdbcOperations.query(findBlockedAccountsSql, Map.of(), accountRowMapper);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void updateBalance(Long accountId, BigDecimal newBalance) {
        AccountBalanceValidator.validateForUpdate(accountId, newBalance);

        int updateRows = namedParameterJdbcOperations.update(updateBalanceSql, Map.of("balance", newBalance, "id", accountId));
        if (updateRows == 0) {
            throw new AccountNotFoundException("Счёт не найден");
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public AccountStatusUpdateResult updateStatus(Long accountId, AccountStatus status) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }
        if (status == null) {
            throw new IllegalArgumentException("Статус не может быть null");
        }
        return namedParameterJdbcOperations.query(
                updateStatusSql,
                Map.of("accountId", accountId, "status", status.name()),
                resultSet -> {
                    if (!resultSet.next()) {
                        throw new AccountNotFoundException("Счёт не найден");
                    }
                    AccountStatus previousStatus = AccountStatus.valueOf(resultSet.getString("status"));
                    if (resultSet.getBoolean("applied")) {
                        return new AccountStatusUpdateResult(resultSet.getString("account_number"), previousStatus);
                    }
                    if (previousStatus == AccountStatus.CLOSED && status != AccountStatus.CLOSED) {
                        throw new InvalidAccountStatusTransitionException("Закрытый счёт нельзя повторно открыть");
                    }
                    if (previousStatus != AccountStatus.CLOSED && status == AccountStatus.CLOSED
                            && resultSet.getBigDecimal("balance").signum() != 0) {
                        throw new InvalidAccountStatusTransitionException("Баланс должен быть равен 0");
                    }
                    throw new IllegalStateException("Не удалось обновить статус счёта");
                }
        );
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Account> findByAccountNumberForUpdate(String accountNumber) {
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Номер счёта не может быть null или пустой строкой");
        }
        List<Account> accounts = namedParameterJdbcOperations.query(findByAccountNumberForUpdateSql, Map.of("accountNumber", accountNumber), accountRowMapper);
        return DataAccessUtils.optionalResult(accounts);
    }

    @Override
    public List<ClientBalanceSummary> getClientBalanceSummary() {
        return namedParameterJdbcOperations.query(getClientBalanceSummarySql, Map.of(), clientBalanceSummaryRowMapper);
    }

    @Override
    public List<ClientBalanceSummary> findRichClients(BigDecimal minTotalBalance) {
        return namedParameterJdbcOperations.query(findRichClientsSql, Map.of("minTotalBalance", minTotalBalance), clientBalanceSummaryRowMapper);
    }

    @Override
    public List<Account> findAccountsWithTransfers() {
        return namedParameterJdbcOperations.query(findAccountsWithTransfersSql, Map.of(), accountRowMapper);
    }
}
