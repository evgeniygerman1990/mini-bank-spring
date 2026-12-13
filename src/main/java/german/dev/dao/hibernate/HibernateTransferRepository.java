package german.dev.dao.hibernate;

import german.dev.domain.Transfer;
import german.dev.domain.TransferStatus;
import german.dev.repository.TransferRepository;
import german.dev.validation.TransferValidator;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Function;

public class HibernateTransferRepository implements TransferRepository {

    private final SessionFactory sessionFactory;

    private final TransferValidator transferValidator;

    @PersistenceContext
    private EntityManager entityManager;

    public HibernateTransferRepository(TransferValidator transferValidator) {
        this.sessionFactory = null;
        this.transferValidator = transferValidator;
    }

    public HibernateTransferRepository(SessionFactory sessionFactory, TransferValidator transferValidator) {
        this.sessionFactory = sessionFactory;
        this.transferValidator = transferValidator;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Transfer save(Transfer transfer) {
        transferValidator.validateForSave(transfer);

        Session session = getTransactionalSession();

        session.persist(transfer);
        return transfer;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transfer> findByAccountId(Long accountId) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }

        String hql = """
                SELECT t
                FROM Transfer t
                JOIN FETCH t.fromAccount
                JOIN FETCH t.toAccount
                WHERE t.fromAccount.id = :accountId OR t.toAccount.id = :accountId
                ORDER BY t.createdAt DESC
                """;
        return executeRead(session -> {
            return session.createQuery(hql, Transfer.class)
                    .setParameter("accountId", accountId)
                    .getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transfer> findOutgoingTransfers(Long accountId) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }

        String hql = """
                SELECT t
                FROM Transfer t
                JOIN FETCH t.fromAccount
                JOIN FETCH t.toAccount
                WHERE t.fromAccount.id = :accountId
                ORDER BY t.createdAt DESC
                """;
        return executeRead(session -> {
            return session.createQuery(hql, Transfer.class)
                    .setParameter("accountId", accountId)
                    .getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transfer> findIncomingTransfers(Long accountId) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }

        String hql = """
                SELECT t
                FROM Transfer t
                JOIN FETCH t.fromAccount
                JOIN FETCH t.toAccount
                WHERE t.toAccount.id = :accountId
                ORDER BY t.createdAt DESC
                """;
        return executeRead(session -> {
            return session.createQuery(hql, Transfer.class)
                    .setParameter("accountId", accountId)
                    .getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transfer> findSuccessfulTransfers() {
        String hql = """
                SELECT t
                FROM Transfer t
                JOIN FETCH t.fromAccount
                JOIN FETCH t.toAccount
                WHERE t.status = :status
                ORDER BY t.createdAt DESC
                """;
        return executeRead(session -> {
            return session.createQuery(hql, Transfer.class)
                    .setParameter("status", TransferStatus.SUCCESS)
                    .getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalOutgoingAmount(Long accountId) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }

        String hql = """
                SELECT COALESCE(SUM(t.amount), 0)
                FROM Transfer t
                WHERE t.fromAccount.id = :accountId
                  AND t.status = :status
                """;
        return executeRead(session -> {
            return session.createQuery(hql, BigDecimal.class)
                    .setParameter("accountId", accountId)
                    .setParameter("status", TransferStatus.SUCCESS)
                    .getSingleResult();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalIncomingAmount(Long accountId) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }

        String hql = """
                SELECT COALESCE(SUM(t.amount), 0)
                FROM Transfer t
                WHERE t.toAccount.id = :accountId
                  AND t.status = :status
                """;
        return executeRead(session -> {
            return session.createQuery(hql, BigDecimal.class)
                    .setParameter("accountId", accountId)
                    .setParameter("status", TransferStatus.SUCCESS)
                    .getSingleResult();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transfer> findTransfersWithoutComment() {
        String hql = """
                SELECT t
                FROM Transfer t
                JOIN FETCH t.fromAccount
                JOIN FETCH t.toAccount
                WHERE t.comment IS NULL
                ORDER BY t.createdAt DESC
                """;
        return executeRead(session -> {
            return session.createQuery(hql, Transfer.class).getResultList();
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transfer> findLargeTransfers(BigDecimal minAmount) {
        if (minAmount == null) {
            throw new IllegalArgumentException("Сумма перевода отсутствует");
        }
        if (minAmount.signum() < 0) {
            throw new IllegalArgumentException("Сумма не может быть отрицательной");
        }

        String hql = """
                SELECT t
                FROM Transfer t
                JOIN FETCH t.fromAccount
                JOIN FETCH t.toAccount
                WHERE t.amount > :minAmount
                ORDER BY t.createdAt DESC
                """;
        return executeRead(session -> {
            return session.createQuery(hql, Transfer.class)
                    .setParameter("minAmount", minAmount)
                    .getResultList();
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
