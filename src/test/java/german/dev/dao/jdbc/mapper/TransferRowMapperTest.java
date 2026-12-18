package german.dev.dao.jdbc.mapper;

import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Client;
import german.dev.domain.Currency;
import german.dev.domain.Transfer;
import german.dev.domain.TransferStatus;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferRowMapperTest {

    @Mock
    private ResultSet resultSet;

    private final TransferRowMapper rowMapper = new TransferRowMapper();

    private static Stream<Arguments> transferScenarios() {
        return Stream.of(
                Arguments.of(TransferStatus.SUCCESS, "Test transfer"),
                Arguments.of(TransferStatus.FAILED, null)
        );
    }

    @ParameterizedTest
    @MethodSource("transferScenarios")
    void shouldMapTransfer(
            TransferStatus transferStatus,
            String comment
    ) throws SQLException {

        Client fromClient = Client.fromDatabaseBuilder()
                .id(1L)
                .fullName("Sender Client")
                .phone("111111111")
                .createdAt(Instant.parse("2025-01-01T10:00:00Z"))
                .build();

        Client toClient = Client.fromDatabaseBuilder()
                .id(2L)
                .fullName("Receiver Client")
                .phone("222222222")
                .createdAt(Instant.parse("2025-02-01T11:00:00Z"))
                .build();

        Account fromAccount = Account.fromDatabaseBuilder()
                .id(10L)
                .accountNumber("001")
                .currency(Currency.RUB)
                .balance(new BigDecimal("1500.50"))
                .status(AccountStatus.ACTIVE)
                .openedAt(Instant.parse("2025-03-01T09:00:00Z"))
                .client(fromClient)
                .build();

        Account toAccount = Account.fromDatabaseBuilder()
                .id(20L)
                .accountNumber("002")
                .currency(Currency.RUB)
                .balance(BigDecimal.ZERO)
                .status(AccountStatus.CLOSED)
                .openedAt(Instant.parse("2025-04-01T12:00:00Z"))
                .closedAt(Instant.parse("2026-06-01T15:00:00Z"))
                .client(toClient)
                .build();

        stubAccount("from_", fromAccount);
        stubAccount("to_", toAccount);

        when(resultSet.getLong("id")).thenReturn(100L);

        when(resultSet.getBigDecimal("amount"))
                .thenReturn(new BigDecimal("500.50"));

        when(resultSet.getString("status"))
                .thenReturn(transferStatus.name());

        when(resultSet.getString("comment"))
                .thenReturn(comment);

        when(resultSet.getObject("created_at", OffsetDateTime.class))
                .thenReturn(
                        OffsetDateTime.parse("2026-01-15T14:30:00+04:00")
                );

        Transfer transfer = rowMapper.mapRow(resultSet, 0);

        assertEquals(100L, transfer.getId());
        assertEquals(new BigDecimal("500.50"), transfer.getAmount());
        assertEquals(transferStatus, transfer.getStatus());
        assertEquals(comment, transfer.getComment());

        assertEquals(
                Instant.parse("2026-01-15T10:30:00Z"),
                transfer.getCreatedAt()
        );

        assertThat(transfer.getFromAccount())
                .usingRecursiveComparison()
                .isEqualTo(fromAccount);

        assertThat(transfer.getToAccount())
                .usingRecursiveComparison()
                .isEqualTo(toAccount);
    }

    private void stubAccount(
            String prefix,
            Account account
    ) throws SQLException {

        Client client = account.getClient();

        when(resultSet.getLong(prefix + "client_id"))
                .thenReturn(client.getId());

        when(resultSet.getString(prefix + "client_name"))
                .thenReturn(client.getFullName());

        when(resultSet.getString(prefix + "client_phone"))
                .thenReturn(client.getPhone());

        when(resultSet.getObject(
                prefix + "client_created_at", OffsetDateTime.class
        )).thenReturn(toOffsetDateTime(client.getCreatedAt()));

        when(resultSet.getLong(prefix + "account_id"))
                .thenReturn(account.getId());

        when(resultSet.getString(prefix + "account_number"))
                .thenReturn(account.getAccountNumber());

        when(resultSet.getString(prefix + "currency"))
                .thenReturn(account.getCurrency().name());

        when(resultSet.getBigDecimal(prefix + "balance"))
                .thenReturn(account.getBalance());

        when(resultSet.getString(prefix + "status"))
                .thenReturn(account.getStatus().name());

        when(resultSet.getObject(
                prefix + "opened_at", OffsetDateTime.class
        )).thenReturn(toOffsetDateTime(account.getOpenedAt()));

        when(resultSet.getObject(
                prefix + "closed_at", OffsetDateTime.class
        )).thenReturn(toOffsetDateTime(account.getClosedAt()));
    }

    private OffsetDateTime toOffsetDateTime(Instant timestamp) {
        return timestamp == null
                ? null
                : timestamp.atOffset(ZoneOffset.ofHours(4));
    }
}