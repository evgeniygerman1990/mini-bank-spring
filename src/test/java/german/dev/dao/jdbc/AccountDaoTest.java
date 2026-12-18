package german.dev.dao.jdbc;

import german.dev.dao.jdbc.mapper.AccountRowMapper;
import german.dev.dao.jdbc.mapper.ClientBalanceSummaryRowMapper;
import german.dev.domain.Account;
import german.dev.repository.dto.ClientBalanceSummary;
import german.dev.util.QueryLoader;
import german.dev.domain.AccountStatus;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidAccountStatusTransitionException;
import german.dev.repository.dto.AccountStatusUpdateResult;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcOperations;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.stream.Stream;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountDaoTest {

    private static final String SQL_PATH = "sql/accounts/";

    @Mock
    private NamedParameterJdbcOperations jdbcOperations;

    @Mock
    private AccountRowMapper accountRowMapper;

    @Mock
    private ClientBalanceSummaryRowMapper clientBalanceSummaryRowMapper;

    @Mock
    private QueryLoader queryLoader;

    @Mock
    private Account account;

    @Mock
    private ResultSet resultSet;

    private AccountDao accountDao;

    @BeforeEach
    void setUp() {
        when(queryLoader.load(anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        accountDao = new AccountDao(
                jdbcOperations,
                accountRowMapper,
                clientBalanceSummaryRowMapper,
                queryLoader
        );
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldFindAccountById(boolean accountExists) {
        String sql = SQL_PATH + "find_by_id.sql";
        var parameters = Map.of("id", 2L);

        when(jdbcOperations.query(sql, parameters, accountRowMapper))
                .thenReturn(accountExists ? List.of(account) : List.of());

        Optional<Account> expected = accountExists
                ? Optional.of(account)
                : Optional.empty();

        assertEquals(expected, accountDao.findById(2L));

        verify(jdbcOperations).query(sql, parameters, accountRowMapper);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldFindAccountByNumber(boolean accountExists) {
        String sql = SQL_PATH + "find_by_account_number.sql";
        var parameters = Map.of("accountNumber", "002");

        when(jdbcOperations.query(sql, parameters, accountRowMapper))
                .thenReturn(accountExists ? List.of(account) : List.of());

        Optional<Account> expected = accountExists
                ? Optional.of(account)
                : Optional.empty();

        assertEquals(expected, accountDao.findByAccountNumber("002"));

        verify(jdbcOperations).query(sql, parameters, accountRowMapper);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldFindAccountByNumberForUpdate(boolean accountExists) {
        String sql = SQL_PATH + "find_by_account_number_for_update.sql";
        var parameters = Map.of("accountNumber", "002");

        when(jdbcOperations.query(sql, parameters, accountRowMapper))
                .thenReturn(accountExists ? List.of(account) : List.of());

        Optional<Account> expected = accountExists
                ? Optional.of(account)
                : Optional.empty();

        assertEquals(
                expected,
                accountDao.findByAccountNumberForUpdate("002")
        );

        verify(jdbcOperations).query(sql, parameters, accountRowMapper);
    }

    @Test
    void shouldFindAccountsByClientId() {
        String sql = SQL_PATH + "find_by_client_id.sql";
        var parameters = Map.of("clientId", 1L);

        when(jdbcOperations.query(sql, parameters, accountRowMapper))
                .thenReturn(List.of(account));

        assertEquals(
                List.of(account),
                accountDao.findAllByClientId(1L)
        );

        verify(jdbcOperations).query(sql, parameters, accountRowMapper);
    }

    @Test
    void shouldFindActiveAccounts() {
        String sql = SQL_PATH + "find_active_accounts.sql";

        when(jdbcOperations.query(sql, Map.of(), accountRowMapper))
                .thenReturn(List.of(account));

        assertEquals(List.of(account), accountDao.findActiveAccounts());

        verify(jdbcOperations).query(sql, Map.of(), accountRowMapper);
    }

    @Test
    void shouldFindBlockedAccounts() {
        String sql = SQL_PATH + "find_blocked_accounts.sql";

        when(jdbcOperations.query(sql, Map.of(), accountRowMapper))
                .thenReturn(List.of(account));

        assertEquals(List.of(account), accountDao.findBlockedAccounts());

        verify(jdbcOperations).query(sql, Map.of(), accountRowMapper);
    }

    @Test
    void shouldFindAccountsByCurrency() {
        String sql = SQL_PATH + "find_by_currency.sql";
        var parameters = Map.of("currency", "RUB");

        when(jdbcOperations.query(sql, parameters, accountRowMapper))
                .thenReturn(List.of(account));

        assertEquals(
                List.of(account),
                accountDao.findAccountsByCurrency("RUB")
        );

        verify(jdbcOperations).query(sql, parameters, accountRowMapper);
    }

    @Test
    void shouldFindAccountsWithBalanceGreaterThan() {
        String sql = SQL_PATH + "find_by_min_balance.sql";
        BigDecimal minBalance = new BigDecimal("1000");

        var parameters = Map.of("minBalance", minBalance);

        when(jdbcOperations.query(sql, parameters, accountRowMapper))
                .thenReturn(List.of(account));

        assertEquals(
                List.of(account),
                accountDao.findAccountsWithBalanceGreaterThan(minBalance)
        );

        verify(jdbcOperations).query(sql, parameters, accountRowMapper);
    }

    @Test
    void shouldGetClientBalanceSummary() {
        String sql = SQL_PATH + "get_client_balance_summary.sql";

        ClientBalanceSummary summary = new ClientBalanceSummary(
                "Test Client",
                2L,
                new BigDecimal("3000"),
                new BigDecimal("1500")
        );

        when(jdbcOperations.query(
                sql, Map.of(), clientBalanceSummaryRowMapper
        )).thenReturn(List.of(summary));

        assertEquals(
                List.of(summary),
                accountDao.getClientBalanceSummary()
        );

        verify(jdbcOperations).query(
                sql, Map.of(), clientBalanceSummaryRowMapper
        );
    }

    @Test
    void shouldFindRichClients() {
        String sql = SQL_PATH + "find_rich_clients.sql";
        BigDecimal minTotalBalance = new BigDecimal("1000");

        var parameters = Map.of("minTotalBalance", minTotalBalance);

        ClientBalanceSummary summary = new ClientBalanceSummary(
                "Test Client",
                2L,
                new BigDecimal("3000"),
                new BigDecimal("1500")
        );

        when(jdbcOperations.query(
                sql, parameters, clientBalanceSummaryRowMapper
        )).thenReturn(List.of(summary));

        assertEquals(
                List.of(summary),
                accountDao.findRichClients(minTotalBalance)
        );

        verify(jdbcOperations).query(
                sql, parameters, clientBalanceSummaryRowMapper
        );
    }

    @Test
    void shouldFindAccountsWithTransfers() {
        String sql = SQL_PATH + "find_accounts_with_transfers.sql";

        when(jdbcOperations.query(sql, Map.of(), accountRowMapper))
                .thenReturn(List.of(account));

        assertEquals(
                List.of(account),
                accountDao.findAccountsWithTransfers()
        );

        verify(jdbcOperations).query(sql, Map.of(), accountRowMapper);
    }

    @Test
    void shouldUpdateBalance() {
        String sql = SQL_PATH + "update_balance.sql";
        BigDecimal newBalance = new BigDecimal("1500.50");

        var parameters = Map.of(
                "balance", newBalance,
                "id", 2L
        );

        when(jdbcOperations.update(sql, parameters)).thenReturn(1);

        assertDoesNotThrow(
                () -> accountDao.updateBalance(2L, newBalance)
        );

        verify(jdbcOperations).update(sql, parameters);
    }

    @Test
    void shouldRejectBalanceUpdateWhenAccountDoesNotExist() {
        String sql = SQL_PATH + "update_balance.sql";
        BigDecimal newBalance = new BigDecimal("1500.50");

        var parameters = Map.of(
                "balance", newBalance,
                "id", 999L
        );

        when(jdbcOperations.update(sql, parameters)).thenReturn(0);

        AccountNotFoundException exception = assertThrows(
                AccountNotFoundException.class,
                () -> accountDao.updateBalance(999L, newBalance)
        );

        assertEquals("Счёт не найден", exception.getMessage());

        verify(jdbcOperations).update(sql, parameters);
    }

    @Test
    void shouldRejectNegativeBalanceBeforeExecutingQuery() {
        assertThrows(
                IllegalArgumentException.class,
                () -> accountDao.updateBalance(2L, new BigDecimal("-100"))
        );

        verifyNoInteractions(jdbcOperations);
    }

    private void stubStatusQuery(Long accountId, AccountStatus status) {
        when(jdbcOperations.query(
                eq(SQL_PATH + "update_status.sql"),
                eq(Map.of(
                        "accountId", accountId,
                        "status", status.name()
                )),
                ArgumentMatchers
                        .<ResultSetExtractor<AccountStatusUpdateResult>>any()
        )).thenAnswer(invocation -> {
            ResultSetExtractor<AccountStatusUpdateResult> extractor =
                    invocation.getArgument(2);

            return extractor.extractData(resultSet);
        });
    }

    @Test
    void shouldUpdateAccountStatus() throws SQLException {
        stubStatusQuery(2L, AccountStatus.BLOCKED);

        when(resultSet.next()).thenReturn(true);
        when(resultSet.getString("status")).thenReturn("ACTIVE");
        when(resultSet.getBoolean("applied")).thenReturn(true);
        when(resultSet.getString("account_number")).thenReturn("002");

        AccountStatusUpdateResult result =
                accountDao.updateStatus(2L, AccountStatus.BLOCKED);

        assertEquals(
                new AccountStatusUpdateResult("002", AccountStatus.ACTIVE),
                result
        );
    }

    @Test
    void shouldRejectNullAccountIdWhenUpdatingStatus() {
        assertThrows(
                IllegalArgumentException.class,
                () -> accountDao.updateStatus(null, AccountStatus.BLOCKED)
        );

        verifyNoInteractions(jdbcOperations);
    }

    @Test
    void shouldRejectNullAccountStatus() {
        assertThrows(
                IllegalArgumentException.class,
                () -> accountDao.updateStatus(2L, null)
        );

        verifyNoInteractions(jdbcOperations);
    }

    @Test
    void shouldRejectStatusUpdateWhenAccountDoesNotExist()
            throws SQLException {

        stubStatusQuery(999L, AccountStatus.BLOCKED);

        when(resultSet.next()).thenReturn(false);

        AccountNotFoundException exception = assertThrows(
                AccountNotFoundException.class,
                () -> accountDao.updateStatus(999L, AccountStatus.BLOCKED)
        );

        assertEquals("Счёт не найден", exception.getMessage());
    }

    @Test
    void shouldRejectReopeningClosedAccount() throws SQLException {
        stubStatusQuery(2L, AccountStatus.ACTIVE);

        when(resultSet.next()).thenReturn(true);
        when(resultSet.getString("status")).thenReturn("CLOSED");
        when(resultSet.getBoolean("applied")).thenReturn(false);

        InvalidAccountStatusTransitionException exception = assertThrows(
                InvalidAccountStatusTransitionException.class,
                () -> accountDao.updateStatus(2L, AccountStatus.ACTIVE)
        );

        assertEquals(
                "Закрытый счёт нельзя повторно открыть",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectClosingAccountWithNonZeroBalance()
            throws SQLException {

        stubStatusQuery(2L, AccountStatus.CLOSED);

        when(resultSet.next()).thenReturn(true);
        when(resultSet.getString("status")).thenReturn("ACTIVE");
        when(resultSet.getBoolean("applied")).thenReturn(false);
        when(resultSet.getBigDecimal("balance"))
                .thenReturn(new BigDecimal("100"));

        InvalidAccountStatusTransitionException exception = assertThrows(
                InvalidAccountStatusTransitionException.class,
                () -> accountDao.updateStatus(2L, AccountStatus.CLOSED)
        );

        assertEquals("Баланс должен быть равен 0", exception.getMessage());
    }

    private static Stream<Arguments> unappliedStatusScenarios() {
        return Stream.of(
                Arguments.of(
                        AccountStatus.ACTIVE,
                        AccountStatus.BLOCKED,
                        null
                ),
                Arguments.of(
                        AccountStatus.CLOSED,
                        AccountStatus.CLOSED,
                        null
                ),
                Arguments.of(
                        AccountStatus.ACTIVE,
                        AccountStatus.CLOSED,
                        BigDecimal.ZERO
                )
        );
    }

    @ParameterizedTest
    @MethodSource("unappliedStatusScenarios")
    void shouldRejectUnappliedStatusUpdate(
            AccountStatus previousStatus,
            AccountStatus requestedStatus,
            BigDecimal balance
    ) throws SQLException {

        stubStatusQuery(2L, requestedStatus);

        when(resultSet.next()).thenReturn(true);
        when(resultSet.getString("status"))
                .thenReturn(previousStatus.name());
        when(resultSet.getBoolean("applied")).thenReturn(false);

        if (balance != null) {
            when(resultSet.getBigDecimal("balance")).thenReturn(balance);
        }

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> accountDao.updateStatus(2L, requestedStatus)
        );

        assertEquals(
                "Не удалось обновить статус счёта",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectInvalidAccountNumberForUpdate(String accountNumber) {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> accountDao.findByAccountNumberForUpdate(accountNumber)
        );

        assertEquals(
                "Номер счёта не может быть null или пустой строкой",
                exception.getMessage()
        );

        verifyNoInteractions(jdbcOperations);
    }
}