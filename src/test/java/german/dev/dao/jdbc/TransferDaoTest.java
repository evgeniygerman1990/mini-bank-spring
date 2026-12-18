package german.dev.dao.jdbc;

import german.dev.dao.jdbc.mapper.TransferRowMapper;
import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Client;
import german.dev.domain.Currency;
import german.dev.domain.Transfer;
import german.dev.util.QueryLoader;
import german.dev.validation.TransferValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcOperations;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferDaoTest {

    private static final String SQL_PATH = "sql/transfers/";

    @Mock
    private NamedParameterJdbcOperations jdbcOperations;

    @Mock
    private TransferValidator transferValidator;

    @Mock
    private TransferRowMapper transferRowMapper;

    @Mock
    private QueryLoader queryLoader;

    @Mock
    private ResultSet resultSet;

    @Mock
    private Transfer storedTransfer;

    private TransferDao transferDao;

    @BeforeEach
    void setUp() {
        when(queryLoader.load(anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        transferDao = new TransferDao(
                jdbcOperations,
                transferValidator,
                transferRowMapper,
                queryLoader
        );
    }

    @Test
    void shouldFindTransfersByAccountId() {
        String sql = SQL_PATH + "find_by_account_id.sql";
        var parameters = Map.of("accountId", 1L);

        when(jdbcOperations.query(sql, parameters, transferRowMapper))
                .thenReturn(List.of(storedTransfer));

        assertEquals(
                List.of(storedTransfer),
                transferDao.findByAccountId(1L)
        );

        verify(jdbcOperations).query(sql, parameters, transferRowMapper);
    }

    @Test
    void shouldFindOutgoingTransfers() {
        String sql = SQL_PATH + "find_outgoing_transfers.sql";
        var parameters = Map.of("accountId", 1L);

        when(jdbcOperations.query(sql, parameters, transferRowMapper))
                .thenReturn(List.of(storedTransfer));

        assertEquals(
                List.of(storedTransfer),
                transferDao.findOutgoingTransfers(1L)
        );

        verify(jdbcOperations).query(sql, parameters, transferRowMapper);
    }

    @Test
    void shouldFindIncomingTransfers() {
        String sql = SQL_PATH + "find_incoming_transfers.sql";
        var parameters = Map.of("accountId", 2L);

        when(jdbcOperations.query(sql, parameters, transferRowMapper))
                .thenReturn(List.of(storedTransfer));

        assertEquals(
                List.of(storedTransfer),
                transferDao.findIncomingTransfers(2L)
        );

        verify(jdbcOperations).query(sql, parameters, transferRowMapper);
    }

    @Test
    void shouldFindSuccessfulTransfers() {
        String sql = SQL_PATH + "find_successful_transfers.sql";

        when(jdbcOperations.query(sql, Map.of(), transferRowMapper))
                .thenReturn(List.of(storedTransfer));

        assertEquals(
                List.of(storedTransfer),
                transferDao.findSuccessfulTransfers()
        );

        verify(jdbcOperations).query(sql, Map.of(), transferRowMapper);
    }

    @Test
    void shouldFindTransfersWithoutComment() {
        String sql = SQL_PATH + "find_transfers_without_comment.sql";

        when(jdbcOperations.query(sql, Map.of(), transferRowMapper))
                .thenReturn(List.of(storedTransfer));

        assertEquals(
                List.of(storedTransfer),
                transferDao.findTransfersWithoutComment()
        );

        verify(jdbcOperations).query(sql, Map.of(), transferRowMapper);
    }

    @Test
    void shouldFindLargeTransfers() {
        String sql = SQL_PATH + "find_large_transfers.sql";
        BigDecimal minAmount = new BigDecimal("1000");

        var parameters = Map.of("minAmount", minAmount);

        when(jdbcOperations.query(sql, parameters, transferRowMapper))
                .thenReturn(List.of(storedTransfer));

        assertEquals(
                List.of(storedTransfer),
                transferDao.findLargeTransfers(minAmount)
        );

        verify(jdbcOperations).query(sql, parameters, transferRowMapper);
    }

    @Test
    void shouldGetTotalOutgoingAmount() {
        String sql = SQL_PATH + "get_total_outgoing_amount.sql";
        var parameters = Map.of("accountId", 1L);

        BigDecimal expected = new BigDecimal("1500.50");

        when(jdbcOperations.queryForObject(
                sql, parameters, BigDecimal.class
        )).thenReturn(expected);

        assertEquals(expected, transferDao.getTotalOutgoingAmount(1L));

        verify(jdbcOperations).queryForObject(
                sql, parameters, BigDecimal.class
        );
    }

    @Test
    void shouldGetTotalIncomingAmount() {
        String sql = SQL_PATH + "get_total_incoming_amount.sql";
        var parameters = Map.of("accountId", 2L);

        BigDecimal expected = new BigDecimal("3000.75");

        when(jdbcOperations.queryForObject(
                sql, parameters, BigDecimal.class
        )).thenReturn(expected);

        assertEquals(expected, transferDao.getTotalIncomingAmount(2L));

        verify(jdbcOperations).queryForObject(
                sql, parameters, BigDecimal.class
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Test transfer"})
    void shouldSaveTransfer(String comment) throws SQLException {
        Transfer transfer = createTransfer(comment);

        when(resultSet.getLong("id")).thenReturn(100L);

        when(resultSet.getObject("created_at", OffsetDateTime.class))
                .thenReturn(
                        OffsetDateTime.parse("2026-01-15T14:30:00+04:00")
                );

        when(jdbcOperations.queryForObject(
                eq(SQL_PATH + "save.sql"),
                any(SqlParameterSource.class),
                ArgumentMatchers.<RowMapper<Transfer>>any()
        )).thenAnswer(invocation -> {
            RowMapper<Transfer> mapper = invocation.getArgument(2);
            return mapper.mapRow(resultSet, 0);
        });

        Transfer result = transferDao.save(transfer);

        assertSame(transfer, result);
        assertEquals(100L, result.getId());

        assertEquals(
                Instant.parse("2026-01-15T10:30:00Z"),
                result.getCreatedAt()
        );

        ArgumentCaptor<MapSqlParameterSource> captor =
                ArgumentCaptor.forClass(MapSqlParameterSource.class);

        InOrder order = inOrder(transferValidator, jdbcOperations);

        order.verify(transferValidator).validateForSave(transfer);

        order.verify(jdbcOperations).queryForObject(
                eq(SQL_PATH + "save.sql"),
                captor.capture(),
                ArgumentMatchers.<RowMapper<Transfer>>any()
        );

        MapSqlParameterSource parameters = captor.getValue();

        assertEquals(1L, parameters.getValue("fromAccountId"));
        assertEquals(2L, parameters.getValue("toAccountId"));
        assertEquals(new BigDecimal("500.50"), parameters.getValue("amount"));
        assertEquals("SUCCESS", parameters.getValue("status"));
        assertEquals(comment, parameters.getValue("comment"));
        assertEquals(Types.VARCHAR, parameters.getSqlType("comment"));
    }

    @Test
    void shouldRejectInvalidTransferBeforeExecutingQuery() {
        Transfer transfer = createTransfer(null);

        IllegalArgumentException expected =
                new IllegalArgumentException("Некорректный перевод");

        doThrow(expected)
                .when(transferValidator)
                .validateForSave(transfer);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> transferDao.save(transfer)
        );

        assertSame(expected, exception);
        assertNull(transfer.getId());
        assertNull(transfer.getCreatedAt());

        verify(transferValidator).validateForSave(transfer);
        verifyNoInteractions(jdbcOperations);
    }

    private Transfer createTransfer(String comment) {
        Client client = new Client("Test Client", "123456789");

        Account fromAccount = Account.fromDatabaseBuilder()
                .id(1L)
                .accountNumber("001")
                .currency(Currency.RUB)
                .balance(new BigDecimal("1500"))
                .status(AccountStatus.ACTIVE)
                .client(client)
                .build();

        Account toAccount = Account.fromDatabaseBuilder()
                .id(2L)
                .accountNumber("002")
                .currency(Currency.RUB)
                .balance(BigDecimal.ZERO)
                .status(AccountStatus.ACTIVE)
                .client(client)
                .build();

        Transfer transfer = new Transfer(
                fromAccount,
                toAccount,
                new BigDecimal("500.50"),
                comment
        );

        transfer.markSuccess();

        return transfer;
    }
}