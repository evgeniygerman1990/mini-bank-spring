package german.dev.dao.hibernate;

import german.dev.domain.Transfer;
import german.dev.domain.TransferStatus;
import german.dev.util.QueryLoader;
import german.dev.validation.TransferValidator;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.hibernate.query.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HibernateTransferRepositoryTest {

    private static final String HQL_PATH = "hql/transfers/";

    @Mock
    private EntityManager entityManager;

    @Mock
    private Session session;

    @Mock
    private TransferValidator transferValidator;

    @Mock
    private QueryLoader queryLoader;

    @Mock
    private Query<Transfer> transferQuery;

    @Mock
    private Query<BigDecimal> amountQuery;

    @Mock
    private Transfer transfer;

    private HibernateTransferRepository repository;

    @BeforeEach
    void setUp() {
        when(queryLoader.load(anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        repository = new HibernateTransferRepository(
                transferValidator,
                queryLoader
        );

        ReflectionTestUtils.setField(
                repository,
                "entityManager",
                entityManager
        );
    }

    private void prepareSession() {
        when(entityManager.unwrap(Session.class)).thenReturn(session);
    }

    private void prepareTransferQuery(String fileName) {
        prepareSession();

        when(session.createQuery(
                HQL_PATH + fileName,
                Transfer.class
        )).thenReturn(transferQuery);
    }

    private void prepareAmountQuery(String fileName) {
        prepareSession();

        when(session.createQuery(
                HQL_PATH + fileName,
                BigDecimal.class
        )).thenReturn(amountQuery);
    }

    @Test
    void shouldSaveTransfer() {
        prepareSession();

        Transfer result = repository.save(transfer);

        assertSame(transfer, result);

        InOrder order = inOrder(transferValidator, entityManager, session);

        order.verify(transferValidator).validateForSave(transfer);
        order.verify(entityManager).unwrap(Session.class);
        order.verify(session).persist(transfer);
    }

    @Test
    void shouldRejectInvalidTransferBeforePersisting() {
        IllegalArgumentException expected =
                new IllegalArgumentException("Некорректный перевод");

        doThrow(expected)
                .when(transferValidator)
                .validateForSave(transfer);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repository.save(transfer)
        );

        assertSame(expected, exception);

        verify(transferValidator).validateForSave(transfer);
        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldFindTransfersByAccountId() {
        prepareTransferQuery("find_by_account_id.hql");

        when(transferQuery.setParameter("accountId", 1L))
                .thenReturn(transferQuery);

        when(transferQuery.getResultList())
                .thenReturn(List.of(transfer));

        assertEquals(
                List.of(transfer),
                repository.findByAccountId(1L)
        );

        verify(transferQuery).setParameter("accountId", 1L);
    }

    @Test
    void shouldFindOutgoingTransfers() {
        prepareTransferQuery("find_outgoing_transfers.hql");

        when(transferQuery.setParameter("accountId", 1L))
                .thenReturn(transferQuery);

        when(transferQuery.getResultList())
                .thenReturn(List.of(transfer));

        assertEquals(
                List.of(transfer),
                repository.findOutgoingTransfers(1L)
        );

        verify(transferQuery).setParameter("accountId", 1L);
    }

    @Test
    void shouldFindIncomingTransfers() {
        prepareTransferQuery("find_incoming_transfers.hql");

        when(transferQuery.setParameter("accountId", 2L))
                .thenReturn(transferQuery);

        when(transferQuery.getResultList())
                .thenReturn(List.of(transfer));

        assertEquals(
                List.of(transfer),
                repository.findIncomingTransfers(2L)
        );

        verify(transferQuery).setParameter("accountId", 2L);
    }

    @Test
    void shouldFindSuccessfulTransfers() {
        prepareTransferQuery("find_successful_transfers.hql");

        when(transferQuery.setParameter(
                "status", TransferStatus.SUCCESS
        )).thenReturn(transferQuery);

        when(transferQuery.getResultList())
                .thenReturn(List.of(transfer));

        assertEquals(
                List.of(transfer),
                repository.findSuccessfulTransfers()
        );

        verify(transferQuery).setParameter(
                "status", TransferStatus.SUCCESS
        );
    }

    @Test
    void shouldFindTransfersWithoutComment() {
        prepareTransferQuery("find_transfers_without_comment.hql");

        when(transferQuery.getResultList())
                .thenReturn(List.of(transfer));

        assertEquals(
                List.of(transfer),
                repository.findTransfersWithoutComment()
        );

        verify(transferQuery).getResultList();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1000"})
    void shouldFindLargeTransfers(String amount) {
        prepareTransferQuery("find_large_transfers.hql");

        BigDecimal minAmount = new BigDecimal(amount);

        when(transferQuery.setParameter("minAmount", minAmount))
                .thenReturn(transferQuery);

        when(transferQuery.getResultList())
                .thenReturn(List.of(transfer));

        assertEquals(
                List.of(transfer),
                repository.findLargeTransfers(minAmount)
        );

        verify(transferQuery).setParameter("minAmount", minAmount);
    }

    @Test
    void shouldGetTotalOutgoingAmount() {
        prepareAmountQuery("get_total_outgoing_amount.hql");

        BigDecimal expected = new BigDecimal("1500.50");

        when(amountQuery.setParameter("accountId", 1L))
                .thenReturn(amountQuery);

        when(amountQuery.setParameter(
                "status", TransferStatus.SUCCESS
        )).thenReturn(amountQuery);

        when(amountQuery.getSingleResult()).thenReturn(expected);

        assertEquals(expected, repository.getTotalOutgoingAmount(1L));

        verify(amountQuery).setParameter("accountId", 1L);
        verify(amountQuery).setParameter(
                "status", TransferStatus.SUCCESS
        );
    }

    @Test
    void shouldGetTotalIncomingAmount() {
        prepareAmountQuery("get_total_incoming_amount.hql");

        BigDecimal expected = new BigDecimal("3000.75");

        when(amountQuery.setParameter("accountId", 2L))
                .thenReturn(amountQuery);

        when(amountQuery.setParameter(
                "status", TransferStatus.SUCCESS
        )).thenReturn(amountQuery);

        when(amountQuery.getSingleResult()).thenReturn(expected);

        assertEquals(expected, repository.getTotalIncomingAmount(2L));

        verify(amountQuery).setParameter("accountId", 2L);
        verify(amountQuery).setParameter(
                "status", TransferStatus.SUCCESS
        );
    }

    @Test
    void shouldRejectNullAccountIdWhenFindingTransfers() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findByAccountId(null)
        );

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectNullAccountIdWhenFindingOutgoingTransfers() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findOutgoingTransfers(null)
        );

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectNullAccountIdWhenFindingIncomingTransfers() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findIncomingTransfers(null)
        );

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectNullAccountIdWhenGettingTotalOutgoingAmount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.getTotalOutgoingAmount(null)
        );

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectNullAccountIdWhenGettingTotalIncomingAmount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.getTotalIncomingAmount(null)
        );

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectNullMinimumTransferAmount() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repository.findLargeTransfers(null)
        );

        assertEquals("Сумма перевода отсутствует", exception.getMessage());

        verifyNoInteractions(entityManager, session);
    }

    @Test
    void shouldRejectNegativeMinimumTransferAmount() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repository.findLargeTransfers(new BigDecimal("-100"))
        );

        assertEquals(
                "Сумма не может быть отрицательной",
                exception.getMessage()
        );

        verifyNoInteractions(entityManager, session);
    }
}