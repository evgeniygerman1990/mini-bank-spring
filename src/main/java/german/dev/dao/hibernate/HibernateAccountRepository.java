package german.dev.dao.hibernate;

import german.dev.config.PersistenceModes;
import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Currency;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidAccountStatusTransitionException;
import german.dev.repository.AccountRepository;
import german.dev.repository.dto.AccountStatusUpdateResult;
import german.dev.repository.dto.ClientBalanceSummary;
import german.dev.util.QueryLoader;
import german.dev.validation.AccountBalanceValidator;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Hibernate;
import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.query.MutationQuery;
import org.hibernate.query.SelectionQuery;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

@Repository
@Profile(PersistenceModes.HIBERNATE)
public class HibernateAccountRepository implements AccountRepository {

    @PersistenceContext
    private EntityManager entityManager;
    private final String findByAccountNumberHql;
    private final String findByStatusHql;
    private final String findByClientIdHql;
    private final String findByCurrencyHql;
    private final String findByMinBalanceHql;
    private final String getClientBalanceSummaryHql;
    private final String findRichClientsHql;
    private final String findAccountsWithTransfersHql;
    private final String updateBalanceHql;
    private final String findLockedAccountStateHql;
    private final String updateStatusHql;

    public HibernateAccountRepository(QueryLoader queryLoader) {
        this.findByAccountNumberHql = queryLoader.load("hql/accounts/find_by_account_number.hql");
        this.findByStatusHql = queryLoader.load("hql/accounts/find_by_status.hql");
        this.findByClientIdHql = queryLoader.load("hql/accounts/find_by_client_id.hql");
        this.findByCurrencyHql = queryLoader.load("hql/accounts/find_by_currency.hql");
        this.findByMinBalanceHql = queryLoader.load("hql/accounts/find_by_min_balance.hql");
        this.getClientBalanceSummaryHql = queryLoader.load("hql/accounts/get_client_balance_summary.hql");
        this.findRichClientsHql = queryLoader.load("hql/accounts/find_rich_clients.hql");
        this.findAccountsWithTransfersHql = queryLoader.load("hql/accounts/find_accounts_with_transfers.hql");
        this.updateBalanceHql = queryLoader.load("hql/accounts/update_balance.hql");
        this.findLockedAccountStateHql = queryLoader.load("hql/accounts/find_locked_account_state.hql");
        this.updateStatusHql = queryLoader.load("hql/accounts/update_status.hql");
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findById(Long id) {
        return executeRead(session -> {
            Account account = session.get(Account.class, id);
            if (account != null) {
                Hibernate.initialize(account.getClient());
            }
            return Optional.ofNullable(account);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findByAccountNumber(String accountNumber) {
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(
                    findByAccountNumberHql, Account.class);
            query.setParameter("accountNumber", accountNumber);
            Account account = query.getSingleResultOrNull();
            if (account != null) {
                Hibernate.initialize(account.getClient());
            }
            return Optional.ofNullable(account);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findAllByClientId(Long clientId) {
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(findByClientIdHql, Account.class);
            query.setParameter("clientId", clientId);
            return query.getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findActiveAccounts() {
        return findByStatus(AccountStatus.ACTIVE);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findBlockedAccounts() {
        return findByStatus(AccountStatus.BLOCKED);
    }


    @Override
    @Transactional(readOnly = true)
    public List<Account> findAccountsWithBalanceGreaterThan(BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException("Сумма не может быть null");
        }
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(findByMinBalanceHql, Account.class);
            query.setParameter("amount", amount);
            return query.getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findAccountsByCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Валюта не может быть null или пустой строкой");
        }
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(findByCurrencyHql, Account.class);
            query.setParameter("currency", Currency.valueOf(currency));
            return query.getResultList();
        });
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void updateBalance(Long accountId, BigDecimal newBalance) {
        AccountBalanceValidator.validateForUpdate(accountId, newBalance);
        Session session = getTransactionalSession();
        MutationQuery query = session.createMutationQuery(updateBalanceHql);
        query.setParameter("newBalance", newBalance);
        query.setParameter("accountId", accountId);
        int updateRows = query.executeUpdate();
        if (updateRows == 0) {
            throw new AccountNotFoundException("Счёт не найден");
        }
        Account account = session.get(Account.class, accountId);
        session.refresh(account);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public AccountStatusUpdateResult updateStatus(Long accountId, AccountStatus status) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }
        if (status == null) {
            throw new IllegalArgumentException("Новый статус не может быть null");
        }
        Session session = getTransactionalSession();
        Account account = session.get(Account.class, accountId, LockMode.PESSIMISTIC_WRITE);
        if (account == null) {
            throw new AccountNotFoundException("Счёт не найден");
        }
        // Read the locked row even when the entity was already cached in this session.
        Object[] lockedState = session.createQuery(
                        findLockedAccountStateHql, Object[].class)
                .setParameter("accountId", accountId)
                .getSingleResultOrNull();
        if (lockedState == null) {
            throw new AccountNotFoundException("Счёт не найден");
        }
        AccountStatus previousStatus = (AccountStatus) lockedState[0];
        boolean alreadyClosed = previousStatus == AccountStatus.CLOSED;
        if (alreadyClosed && status != AccountStatus.CLOSED) {
            throw new InvalidAccountStatusTransitionException("Закрытый счёт нельзя повторно открыть");
        }
        if (!alreadyClosed && status == AccountStatus.CLOSED && ((BigDecimal) lockedState[1]).signum() != 0) {
            throw new InvalidAccountStatusTransitionException("Баланс должен быть равен 0");
        }

        MutationQuery query = session.createMutationQuery(updateStatusHql);
        query.setParameter("status", status);
        query.setParameter("closedStatus", AccountStatus.CLOSED);
        query.setParameter("accountId", accountId);
        int updateRows = query.executeUpdate();
        if (updateRows == 0) {
            throw new AccountNotFoundException("Счёт не найден");
        }
        session.refresh(account);
        return new AccountStatusUpdateResult((String) lockedState[2], previousStatus);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Account> findByAccountNumberForUpdate(String accountNumber) {
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Номер счёта не может быть null или пустой строкой");
        }
        Session session = getTransactionalSession();
        SelectionQuery<Account> query =
                session.createQuery(findByAccountNumberHql, Account.class);
        query.setParameter("accountNumber", accountNumber);
        query.setHibernateLockMode(LockMode.PESSIMISTIC_WRITE);
        Account account = query.getSingleResultOrNull();
        if (account != null) {
            Hibernate.initialize(account.getClient());
        }
        return Optional.ofNullable(account);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientBalanceSummary> getClientBalanceSummary() {
        return executeRead(session -> {
            SelectionQuery<ClientBalanceSummary> query =
                    session.createQuery(
                            getClientBalanceSummaryHql,
                            ClientBalanceSummary.class
                    );
            return query.getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientBalanceSummary> findRichClients(BigDecimal minTotalBalance) {
        if (minTotalBalance == null) {
            throw new IllegalArgumentException("Минимальный баланс не может быть null");
        }
        if (minTotalBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Минимальный баланс не может быть отрицательным");
        }
        return executeRead(session -> {
            SelectionQuery<ClientBalanceSummary> query =
                    session.createQuery(
                            findRichClientsHql,
                            ClientBalanceSummary.class);
            query.setParameter("minTotalBalance", minTotalBalance);
            return query.getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findAccountsWithTransfers() {
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(findAccountsWithTransfersHql, Account.class);
            return query.getResultList();
        });
    }

    private Session getTransactionalSession() {
        if (!entityManager.isJoinedToTransaction()) {
            throw new IllegalStateException("Spring-транзакция не активна");
        }
        return entityManager.unwrap(Session.class);
    }

    private List<Account> findByStatus(AccountStatus status) {
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(findByStatusHql, Account.class);
            query.setParameter("status", status);
            return query.getResultList();
        });
    }

    private <T> T executeRead(Function<Session, T> action) {
        return action.apply(getTransactionalSession());
    }
}