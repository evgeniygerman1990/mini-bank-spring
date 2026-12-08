package german.dev.dao.hibernate;

import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Currency;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidAccountStatusTransitionException;
import german.dev.repository.AccountRepository;
import german.dev.repository.dto.AccountStatusUpdateResult;
import german.dev.repository.dto.ClientBalanceSummary;
import german.dev.validation.AccountBalanceValidator;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.hibernate.query.SelectionQuery;
import org.hibernate.Hibernate;
import org.hibernate.SessionFactory;
import org.hibernate.Session;
import org.hibernate.query.MutationQuery;
import org.hibernate.LockMode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.function.Function;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

public class HibernateAccountRepository implements AccountRepository {

    private final SessionFactory sessionFactory;

    @PersistenceContext
    private EntityManager entityManager;

    public HibernateAccountRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public HibernateAccountRepository() {
        this.sessionFactory = null;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findById(Long id) {
        return executeRead(session -> {
            Account account = session.get(Account.class, id);
            if(account != null) {
                Hibernate.initialize(account.getClient());
            }
            return Optional.ofNullable(account);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findByAccountNumber(String accountNumber) {
        String hql = """
        FROM Account a
        WHERE a.accountNumber = :accountNumber
        """;
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(hql, Account.class);
            query.setParameter("accountNumber", accountNumber);
            Account account = query.getSingleResultOrNull();
            if(account != null) {
                Hibernate.initialize(account.getClient());
            }
            return Optional.ofNullable(account);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findAllByClientId(Long clientId) {
        String hql = """
                FROM Account a
                JOIN FETCH a.client
                WHERE a.client.id = :clientId
                """;
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(hql, Account.class);
            query.setParameter("clientId", clientId);
            return query.getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findActiveAccounts() {
        String hql = """
                FROM Account a
                JOIN FETCH a.client
                WHERE a.status = :status
                """;
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(hql, Account.class);
            query.setParameter("status", AccountStatus.ACTIVE);
            return query.getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findAccountsWithBalanceGreaterThan(BigDecimal amount) {
        if(amount == null) {
            throw new IllegalArgumentException("Сумма не может быть null");
        }
        String hql = """
                FROM Account a
                JOIN FETCH a.client
                WHERE a.balance > :amount
                """;
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(hql, Account.class);
            query.setParameter("amount", amount);
            return query.getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findAccountsByCurrency(String currency) {
        if(currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Валюта не может быть null или пустой строкой");
        }
        String hql = """
                FROM Account a
                JOIN FETCH a.client
                WHERE a.currency = :currency
                """;
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(hql, Account.class);
            query.setParameter("currency", Currency.valueOf(currency));
            return query.getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findBlockedAccounts() {
        String hql = """
                FROM Account a
                JOIN FETCH a.client
                WHERE a.status = :status
                """;
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(hql, Account.class);
            query.setParameter("status", AccountStatus.BLOCKED);
            return query.getResultList();
        });
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void updateBalance(Long accountId, BigDecimal newBalance) {
        AccountBalanceValidator.validateForUpdate(accountId, newBalance);
        Session session = getTransactionalSession();
        String hql = """
                UPDATE Account a
                SET a.balance = :newBalance
                WHERE a.id = :accountId
                """;
        MutationQuery query = session.createMutationQuery(hql);
        query.setParameter("newBalance", newBalance);
        query.setParameter("accountId", accountId);
        int updateRows = query.executeUpdate();
        if(updateRows == 0) {
            throw new AccountNotFoundException("Счёт не найден");
        }
        Account account = session.get(Account.class, accountId);
        session.refresh(account);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public AccountStatusUpdateResult updateStatus(Long accountId, AccountStatus status) {
        if(accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }
        if(status == null) {
            throw new IllegalArgumentException("Новый статус не может быть null");
        }
        Session session = getTransactionalSession();
        Account account = session.get(Account.class, accountId, LockMode.PESSIMISTIC_WRITE);
        if (account == null) {
            throw new AccountNotFoundException("Счёт не найден");
        }
        // Read the locked row even when the entity was already cached in this session.
        Object[] lockedState = session.createQuery(
                        "select a.status, a.balance, a.accountNumber from Account a where a.id = :accountId", Object[].class)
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

        String hql = """
                UPDATE Account a
                SET a.status = :status,
                    a.closedAt = CASE
                        WHEN :status = :closedStatus THEN COALESCE(a.closedAt, instant)
                        ELSE a.closedAt
                    END
                WHERE a.id = :accountId
                """;
        MutationQuery query = session.createMutationQuery(hql);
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
        if(accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Номер счёта не может быть null или пустой строкой");
        }
        Session session = getTransactionalSession();
        String hql = """
                FROM Account a
                WHERE a.accountNumber = :accountNumber
                """;
        SelectionQuery<Account> query = session.createQuery(hql, Account.class);
        query.setParameter("accountNumber", accountNumber);
        query.setHibernateLockMode(LockMode.PESSIMISTIC_WRITE);
        Account account = query.getSingleResultOrNull();
        if(account != null) {
            Hibernate.initialize(account.getClient());
        }
        return Optional.ofNullable(account);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientBalanceSummary> getClientBalanceSummary() {
        String hql = """
                SELECT c.fullName,
                COUNT(a.id) AS account_count,
                COALESCE(SUM(a.balance), 0) AS total_balance,
                CAST(ROUND(COALESCE(AVG(a.balance), 0), 2) AS BigDecimal) AS average_balance
                FROM Client c
                LEFT JOIN c.accounts a
                GROUP BY c.id, c.fullName
                """;
        return executeRead(session -> {
            SelectionQuery<Object[]> query = session.createQuery(hql, Object[].class);
            List<Object[]> rows = query.getResultList();
            List<ClientBalanceSummary> summaries = new ArrayList<>();
            for (Object[] row : rows) {
                String fullName = (String) row[0];
                long accountCount = (Long) row[1];
                BigDecimal totalBalance = (BigDecimal) row[2];
                BigDecimal averageBalance = (BigDecimal) row[3];
                ClientBalanceSummary summary = new ClientBalanceSummary(fullName, accountCount,
                        totalBalance, averageBalance);
                summaries.add(summary);
            }
            return summaries;
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientBalanceSummary> findRichClients(BigDecimal minTotalBalance) {
        String hql = """
                SELECT c.fullName,
                COUNT(a.id) AS account_count,
                COALESCE(SUM(a.balance), 0) AS total_balance,
                CAST(ROUND(COALESCE(AVG(a.balance), 0), 2) AS BigDecimal) AS average_balance
                FROM Client c
                LEFT JOIN c.accounts a
                GROUP BY c.id, c.fullName
                HAVING COALESCE(SUM(a.balance), 0) > :minTotalBalance
                """;
        if (minTotalBalance == null) {
            throw new IllegalArgumentException("Минимальный баланс не может быть null");
        }
        if (minTotalBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Минимальный баланс не может быть отрицательным");
        }
        return executeRead(session -> {
            SelectionQuery<Object[]> query = session.createQuery(hql, Object[].class);
            query.setParameter("minTotalBalance", minTotalBalance);
            List<Object[]> rows = query.getResultList();
            List<ClientBalanceSummary> summaries = new ArrayList<>();
            for (Object[] objects : rows) {
                String fullName = (String) objects[0];
                long accountCount = (Long) objects[1];
                BigDecimal totalBalance = (BigDecimal) objects[2];
                BigDecimal averageBalance = (BigDecimal) objects[3];
                ClientBalanceSummary summary = new ClientBalanceSummary(fullName, accountCount,
                        totalBalance, averageBalance);
                summaries.add(summary);
            }
            return summaries;
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> findAccountsWithTransfers() {
        String hql = """
                FROM Account a
                JOIN FETCH a.client
                WHERE EXISTS (
                      SELECT 1
                      FROM Transfer t
                      WHERE t.fromAccount.id = a.id
                      OR t.toAccount.id = a.id
                )
                """;
        return executeRead(session -> {
            SelectionQuery<Account> query = session.createQuery(hql, Account.class);
            return query.getResultList();
        });
    }

    private Session getTransactionalSession() {
        if (entityManager != null) {
            if (!entityManager.isJoinedToTransaction()) {
                throw new IllegalStateException("Spring-транзакция не активна");
            }
            return entityManager.unwrap(Session.class);
        }

        Session session = HibernateSessionContext.getCurrentSession();
        if (session == null) {
            throw new IllegalStateException("Транзакционная сессия отсутствует");
        }
        if (!session.getTransaction().isActive()) {
            throw new IllegalStateException("Hibernate-транзакция не активна");
        }
        return session;
    }

    private <T> T executeRead(Function<Session, T> action) {
        if (entityManager != null) {
            return action.apply(getTransactionalSession());
        }

        try (Session session = sessionFactory.openSession()) {
            return action.apply(session);
        }
    }
}




