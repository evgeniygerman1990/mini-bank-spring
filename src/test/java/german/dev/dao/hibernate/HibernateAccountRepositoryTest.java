package german.dev.dao.hibernate;

import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Client;
import german.dev.domain.Currency;
import german.dev.repository.dto.ClientBalanceSummary;
import german.dev.util.QueryLoader;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidAccountStatusTransitionException;
import german.dev.repository.dto.AccountStatusUpdateResult;
import org.hibernate.query.MutationQuery;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import jakarta.persistence.EntityManager;
import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.query.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.stream.Stream;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HibernateAccountRepositoryTest {

    private static final String HQL_PATH = "hql/accounts/";

    @Mock
    private EntityManager entityManager;

    @Mock
    private Session session;

    @Mock
    private QueryLoader queryLoader;

    @Mock
    private Query<Account> accountQuery;

    @Mock
    private Query<ClientBalanceSummary> summaryQuery;

    @Mock
    private MutationQuery mutationQuery;

    @Mock
    private Query<Object[]> lockedStateQuery;

    private HibernateAccountRepository repository;

    private final Account account = Account.fromDatabaseBuilder()
            .id(2L)
            .accountNumber("002")
            .currency(Currency.RUB)
            .balance(new BigDecimal("1500"))
            .status(AccountStatus.ACTIVE)
            .client(new Client("Test Client", "123456789"))
            .build();

    @BeforeEach
    void setUp() {
        when(queryLoader.load(anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        repository = new HibernateAccountRepository(queryLoader);

        ReflectionTestUtils.setField(
                repository,
                "entityManager",
                entityManager
        );
    }

    private void prepareSession() {
        when(entityManager.unwrap(Session.class)).thenReturn(session);
    }

    private void prepareAccountQuery(String fileName) {
        prepareSession();

        when(session.createQuery(
                HQL_PATH + fileName,
                Account.class
        )).thenReturn(accountQuery);
    }

    private void prepareSummaryQuery(String fileName) {
        prepareSession();

        when(session.createQuery(
                HQL_PATH + fileName,
                ClientBalanceSummary.class
        )).thenReturn(summaryQuery);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldFindAccountById(boolean accountExists) {
        prepareSession();

        when(session.get(Account.class, 2L))
                .thenReturn(accountExists ? account : null);

        Optional<Account> expected = accountExists
                ? Optional.of(account)
                : Optional.empty();

        assertEquals(expected, repository.findById(2L));

        verify(session).get(Account.class, 2L);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldFindAccountByNumber(boolean accountExists) {
        prepareAccountQuery("find_by_account_number.hql");

        when(accountQuery.getSingleResultOrNull())
                .thenReturn(accountExists ? account : null);

        Optional<Account> expected = accountExists
                ? Optional.of(account)
                : Optional.empty();

        assertEquals(expected, repository.findByAccountNumber("002"));

        verify(accountQuery).setParameter("accountNumber", "002");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldFindAccountByNumberForUpdate(boolean accountExists) {
        prepareAccountQuery("find_by_account_number.hql");

        when(accountQuery.getSingleResultOrNull())
                .thenReturn(accountExists ? account : null);

        Optional<Account> expected = accountExists
                ? Optional.of(account)
                : Optional.empty();

        assertEquals(
                expected,
                repository.findByAccountNumberForUpdate("002")
        );

        verify(accountQuery).setParameter("accountNumber", "002");
        verify(accountQuery).setHibernateLockMode(
                LockMode.PESSIMISTIC_WRITE
        );
    }

    @Test
    void shouldFindAccountsByClientId() {
        prepareAccountQuery("find_by_client_id.hql");

        when(accountQuery.getResultList())
                .thenReturn(List.of(account));

        assertEquals(
                List.of(account),
                repository.findAllByClientId(1L)
        );

        verify(accountQuery).setParameter("clientId", 1L);
    }

    @Test
    void shouldFindActiveAccounts() {
        prepareAccountQuery("find_by_status.hql");

        when(accountQuery.getResultList())
                .thenReturn(List.of(account));

        assertEquals(List.of(account), repository.findActiveAccounts());

        verify(accountQuery).setParameter(
                "status", AccountStatus.ACTIVE
        );
    }

    @Test
    void shouldFindBlockedAccounts() {
        prepareAccountQuery("find_by_status.hql");

        Account blockedAccount = Account.fromDatabaseBuilder()
                .id(3L)
                .accountNumber("003")
                .currency(Currency.RUB)
                .balance(BigDecimal.ZERO)
                .status(AccountStatus.BLOCKED)
                .client(account.getClient())
                .build();

        when(accountQuery.getResultList())
                .thenReturn(List.of(blockedAccount));

        assertEquals(
                List.of(blockedAccount),
                repository.findBlockedAccounts()
        );

        verify(accountQuery).setParameter(
                "status", AccountStatus.BLOCKED
        );
    }

    @Test
    void shouldFindAccountsByCurrency() {
        prepareAccountQuery("find_by_currency.hql");

        when(accountQuery.getResultList())
                .thenReturn(List.of(account));

        assertEquals(
                List.of(account),
                repository.findAccountsByCurrency("RUB")
        );

        verify(accountQuery).setParameter("currency", Currency.RUB);
    }

    @Test
    void shouldFindAccountsWithBalanceGreaterThan() {
        prepareAccountQuery("find_by_min_balance.hql");

        BigDecimal amount = new BigDecimal("1000");

        when(accountQuery.getResultList())
                .thenReturn(List.of(account));

        assertEquals(
                List.of(account),
                repository.findAccountsWithBalanceGreaterThan(amount)
        );

        verify(accountQuery).setParameter("amount", amount);
    }

    @Test
    void shouldGetClientBalanceSummary() {
        prepareSummaryQuery("get_client_balance_summary.hql");

        ClientBalanceSummary summary = new ClientBalanceSummary(
                "Test Client",
                2L,
                new BigDecimal("3000"),
                new BigDecimal("1500")
        );

        when(summaryQuery.getResultList())
                .thenReturn(List.of(summary));

        assertEquals(
                List.of(summary),
                repository.getClientBalanceSummary()
        );

        verify(summaryQuery).getResultList();
    }

    @Test
    void shouldFindRichClients() {
        prepareSummaryQuery("find_rich_clients.hql");

        BigDecimal minTotalBalance = new BigDecimal("1000");

        ClientBalanceSummary summary = new ClientBalanceSummary(
                "Test Client",
                2L,
                new BigDecimal("3000"),
                new BigDecimal("1500")
        );

        when(summaryQuery.getResultList())
                .thenReturn(List.of(summary));

        assertEquals(
                List.of(summary),
                repository.findRichClients(minTotalBalance)
        );

        verify(summaryQuery).setParameter(
                "minTotalBalance", minTotalBalance
        );
    }

    @Test
    void shouldFindAccountsWithTransfers() {
        prepareAccountQuery("find_accounts_with_transfers.hql");

        when(accountQuery.getResultList())
                .thenReturn(List.of(account));

        assertEquals(
                List.of(account),
                repository.findAccountsWithTransfers()
        );

        verify(accountQuery).getResultList();
    }

    @Test
    void shouldUpdateBalanceAndRefreshAccount() {
        prepareSession();

        BigDecimal newBalance = new BigDecimal("2000");

        when(session.createMutationQuery(HQL_PATH + "update_balance.hql"))
                .thenReturn(mutationQuery);

        when(mutationQuery.executeUpdate()).thenReturn(1);
        when(session.get(Account.class, 2L)).thenReturn(account);

        assertDoesNotThrow(
                () -> repository.updateBalance(2L, newBalance)
        );

        verify(mutationQuery).setParameter("newBalance", newBalance);
        verify(mutationQuery).setParameter("accountId", 2L);
        verify(mutationQuery).executeUpdate();

        verify(session).refresh(account);
    }

    @Test
    void shouldRejectBalanceUpdateWhenAccountDoesNotExist() {
        prepareSession();

        when(session.createMutationQuery(HQL_PATH + "update_balance.hql"))
                .thenReturn(mutationQuery);

        when(mutationQuery.executeUpdate()).thenReturn(0);

        AccountNotFoundException exception = assertThrows(
                AccountNotFoundException.class,
                () -> repository.updateBalance(999L, new BigDecimal("1000"))
        );

        assertEquals("Счёт не найден", exception.getMessage());

        verify(session, never()).get(Account.class, 999L);
    }

    @Test
    void shouldRejectNegativeBalanceBeforeExecutingQuery() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.updateBalance(2L, new BigDecimal("-100"))
        );

        verifyNoInteractions(entityManager, session);
    }

    private void prepareLockedState(Object[] lockedState) {
        prepareSession();

        when(session.get(
                Account.class, 2L, LockMode.PESSIMISTIC_WRITE
        )).thenReturn(account);

        when(session.createQuery(
                HQL_PATH + "find_locked_account_state.hql",
                Object[].class
        )).thenReturn(lockedStateQuery);

        when(lockedStateQuery.setParameter("accountId", 2L))
                .thenReturn(lockedStateQuery);

        when(lockedStateQuery.getSingleResultOrNull())
                .thenReturn(lockedState);
    }

    private static Stream<Arguments> validStatusTransitions() {
        return Stream.of(
                Arguments.of(
                        AccountStatus.ACTIVE,
                        AccountStatus.BLOCKED,
                        new BigDecimal("1500")
                ),
                Arguments.of(
                        AccountStatus.ACTIVE,
                        AccountStatus.CLOSED,
                        BigDecimal.ZERO
                ),
                Arguments.of(
                        AccountStatus.CLOSED,
                        AccountStatus.CLOSED,
                        BigDecimal.ZERO
                )
        );
    }

    @ParameterizedTest
    @MethodSource("validStatusTransitions")
    void shouldUpdateAccountStatus(
            AccountStatus previousStatus,
            AccountStatus requestedStatus,
            BigDecimal balance
    ) {
        prepareLockedState(
                new Object[]{previousStatus, balance, "002"}
        );

        when(session.createMutationQuery(HQL_PATH + "update_status.hql"))
                .thenReturn(mutationQuery);

        when(mutationQuery.executeUpdate()).thenReturn(1);

        AccountStatusUpdateResult result =
                repository.updateStatus(2L, requestedStatus);

        assertEquals(
                new AccountStatusUpdateResult("002", previousStatus),
                result
        );

        verify(session).get(
                Account.class, 2L, LockMode.PESSIMISTIC_WRITE
        );

        verify(lockedStateQuery).setParameter("accountId", 2L);

        verify(mutationQuery).setParameter("status", requestedStatus);
        verify(mutationQuery).setParameter(
                "closedStatus", AccountStatus.CLOSED
        );
        verify(mutationQuery).setParameter("accountId", 2L);
        verify(mutationQuery).executeUpdate();

        verify(session).refresh(account);
    }

    @Test
    void shouldRejectNullAccountIdWhenUpdatingStatus() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.updateStatus(null, AccountStatus.BLOCKED)
        );

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectNullAccountStatus() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.updateStatus(2L, null)
        );

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectStatusUpdateWhenAccountDoesNotExist() {
        prepareSession();

        when(session.get(
                Account.class, 2L, LockMode.PESSIMISTIC_WRITE
        )).thenReturn(null);

        AccountNotFoundException exception = assertThrows(
                AccountNotFoundException.class,
                () -> repository.updateStatus(2L, AccountStatus.BLOCKED)
        );

        assertEquals("Счёт не найден", exception.getMessage());

        verify(session, never()).createMutationQuery(anyString());
    }

    @Test
    void shouldRejectStatusUpdateWhenLockedStateIsMissing() {
        prepareLockedState(null);

        AccountNotFoundException exception = assertThrows(
                AccountNotFoundException.class,
                () -> repository.updateStatus(2L, AccountStatus.BLOCKED)
        );

        assertEquals("Счёт не найден", exception.getMessage());

        verify(session, never()).createMutationQuery(anyString());
    }

    @Test
    void shouldRejectReopeningClosedAccount() {
        prepareLockedState(
                new Object[]{AccountStatus.CLOSED, BigDecimal.ZERO, "002"}
        );

        InvalidAccountStatusTransitionException exception = assertThrows(
                InvalidAccountStatusTransitionException.class,
                () -> repository.updateStatus(2L, AccountStatus.ACTIVE)
        );

        assertEquals(
                "Закрытый счёт нельзя повторно открыть",
                exception.getMessage()
        );

        verify(session, never()).createMutationQuery(anyString());
    }

    @Test
    void shouldRejectClosingAccountWithNonZeroBalance() {
        prepareLockedState(
                new Object[]{
                        AccountStatus.ACTIVE,
                        new BigDecimal("100"),
                        "002"
                }
        );

        InvalidAccountStatusTransitionException exception = assertThrows(
                InvalidAccountStatusTransitionException.class,
                () -> repository.updateStatus(2L, AccountStatus.CLOSED)
        );

        assertEquals("Баланс должен быть равен 0", exception.getMessage());

        verify(session, never()).createMutationQuery(anyString());
    }

    @Test
    void shouldRejectStatusUpdateWhenNoRowsWereUpdated() {
        prepareLockedState(
                new Object[]{AccountStatus.ACTIVE, BigDecimal.ZERO, "002"}
        );

        when(session.createMutationQuery(HQL_PATH + "update_status.hql"))
                .thenReturn(mutationQuery);

        when(mutationQuery.executeUpdate()).thenReturn(0);

        AccountNotFoundException exception = assertThrows(
                AccountNotFoundException.class,
                () -> repository.updateStatus(2L, AccountStatus.BLOCKED)
        );

        assertEquals("Счёт не найден", exception.getMessage());

        verify(session, never()).refresh(account);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectInvalidAccountNumberForUpdate(String accountNumber) {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findByAccountNumberForUpdate(accountNumber)
        );

        verifyNoInteractions(entityManager, session);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectEmptyCurrency(String currency) {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findAccountsByCurrency(currency)
        );

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectNullMinimumBalance() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findAccountsWithBalanceGreaterThan(null)
        );

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectNullMinimumTotalBalance() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findRichClients(null)
        );

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectNegativeMinimumTotalBalance() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findRichClients(new BigDecimal("-100"))
        );

        verifyNoInteractions(entityManager, session);
    }
}