package german.dev.dao.hibernate;

import german.dev.config.PersistenceModes;
import german.dev.domain.Transfer;
import german.dev.domain.TransferStatus;
import german.dev.repository.TransferRepository;
import german.dev.util.QueryLoader;
import german.dev.validation.TransferValidator;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Repository
@Profile(PersistenceModes.HIBERNATE)
@Transactional(readOnly = true)
public class HibernateTransferRepository implements TransferRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private final TransferValidator transferValidator;
    private final String findByAccountIdHql;
    private final String findOutgoingTransfersHql;
    private final String findIncomingTransfersHql;
    private final String findSuccessfulTransfersHql;
    private final String findTransfersWithoutCommentHql;
    private final String findLargeTransfersHql;
    private final String getTotalOutgoingAmountHql;
    private final String getTotalIncomingAmountHql;

    public HibernateTransferRepository(TransferValidator transferValidator, QueryLoader queryLoader) {
        this.transferValidator = transferValidator;
        this.findByAccountIdHql = queryLoader.load("hql/transfers/find_by_account_id.hql");
        this.findOutgoingTransfersHql = queryLoader.load("hql/transfers/find_outgoing_transfers.hql");
        this.findIncomingTransfersHql = queryLoader.load("hql/transfers/find_incoming_transfers.hql");
        this.findSuccessfulTransfersHql = queryLoader.load("hql/transfers/find_successful_transfers.hql");
        this.findTransfersWithoutCommentHql = queryLoader.load("hql/transfers/find_transfers_without_comment.hql");
        this.findLargeTransfersHql = queryLoader.load("hql/transfers/find_large_transfers.hql");
        this.getTotalOutgoingAmountHql = queryLoader.load("hql/transfers/get_total_outgoing_amount.hql");
        this.getTotalIncomingAmountHql = queryLoader.load("hql/transfers/get_total_incoming_amount.hql");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Transfer save(Transfer transfer) {
        transferValidator.validateForSave(transfer);

        Session session = getSession();

        session.persist(transfer);
        return transfer;
    }

    @Override
    public List<Transfer> findByAccountId(Long accountId) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }
        Session session = getSession();
        return session.createQuery(findByAccountIdHql, Transfer.class)
                .setParameter("accountId", accountId)
                .getResultList();
    }

    @Override
    public List<Transfer> findOutgoingTransfers(Long accountId) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }
        Session session = getSession();
        return session.createQuery(findOutgoingTransfersHql, Transfer.class)
                .setParameter("accountId", accountId)
                .getResultList();
    }

    @Override
    public List<Transfer> findIncomingTransfers(Long accountId) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }
        Session session = getSession();
        return session.createQuery(findIncomingTransfersHql, Transfer.class)
                .setParameter("accountId", accountId)
                .getResultList();
    }

    @Override
    public List<Transfer> findSuccessfulTransfers() {
        Session session = getSession();
        return session.createQuery(findSuccessfulTransfersHql, Transfer.class)
                .setParameter("status", TransferStatus.SUCCESS)
                .getResultList();
    }

    @Override
    public BigDecimal getTotalOutgoingAmount(Long accountId) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }
        Session session = getSession();
        return session.createQuery(getTotalOutgoingAmountHql, BigDecimal.class)
                .setParameter("accountId", accountId)
                .setParameter("status", TransferStatus.SUCCESS)
                .getSingleResult();
    }

    @Override
    public BigDecimal getTotalIncomingAmount(Long accountId) {
        if (accountId == null) {
            throw new IllegalArgumentException("ID счёта не может быть null");
        }
        Session session = getSession();
        return session.createQuery(getTotalIncomingAmountHql, BigDecimal.class)
                .setParameter("accountId", accountId)
                .setParameter("status", TransferStatus.SUCCESS)
                .getSingleResult();
    }

    @Override
    public List<Transfer> findTransfersWithoutComment() {
        Session session = getSession();
        return session.createQuery(findTransfersWithoutCommentHql, Transfer.class).getResultList();
    }

    @Override
    public List<Transfer> findLargeTransfers(BigDecimal minAmount) {
        if (minAmount == null) {
            throw new IllegalArgumentException("Сумма перевода отсутствует");
        }
        if (minAmount.signum() < 0) {
            throw new IllegalArgumentException("Сумма не может быть отрицательной");
        }
        Session session = getSession();
        return session.createQuery(findLargeTransfersHql, Transfer.class)
                .setParameter("minAmount", minAmount)
                .getResultList();
    }

    private Session getSession() {
        return entityManager.unwrap(Session.class);
    }
}