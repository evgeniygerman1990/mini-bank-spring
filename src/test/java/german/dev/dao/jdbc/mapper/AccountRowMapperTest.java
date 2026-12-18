package german.dev.dao.jdbc.mapper;

import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Currency;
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
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountRowMapperTest {

    @Mock
    private ResultSet resultSet;

    private final AccountRowMapper rowMapper = new AccountRowMapper();

    private static Stream<Arguments> accountScenarios() {
        return Stream.of(
                Arguments.of(
                        AccountStatus.ACTIVE,
                        null,
                        null
                ),
                Arguments.of(
                        AccountStatus.CLOSED,
                        OffsetDateTime.parse("2026-01-15T13:45:00+04:00"),
                        Instant.parse("2026-01-15T09:45:00Z")
                )
        );
    }

    @ParameterizedTest
    @MethodSource("accountScenarios")
    void shouldMapAccount(
            AccountStatus accountStatus,
            OffsetDateTime closedDate,
            Instant expectedClosedAt
    ) throws SQLException {

        when(resultSet.getLong("id")).thenReturn(2L);
        when(resultSet.getString("account_number")).thenReturn("002");
        when(resultSet.getBigDecimal("balance"))
                .thenReturn(BigDecimal.ZERO);
        when(resultSet.getString("currency")).thenReturn("RUB");
        when(resultSet.getString("status"))
                .thenReturn(accountStatus.name());

        when(resultSet.getObject("opened_at", OffsetDateTime.class))
                .thenReturn(
                        OffsetDateTime.parse("2025-03-12T18:30:00+04:00")
                );

        when(resultSet.getObject("closed_at", OffsetDateTime.class))
                .thenReturn(closedDate);

        when(resultSet.getLong("client_id_result")).thenReturn(1L);
        when(resultSet.getString("full_name")).thenReturn("Test Client");
        when(resultSet.getString("phone")).thenReturn("123456789");

        when(resultSet.getObject("client_created_at", OffsetDateTime.class))
                .thenReturn(
                        OffsetDateTime.parse("2025-01-01T14:00:00+04:00")
                );

        Account account = rowMapper.mapRow(resultSet, 0);

        assertEquals(2L, account.getId());
        assertEquals("002", account.getAccountNumber());
        assertEquals(BigDecimal.ZERO, account.getBalance());
        assertEquals(Currency.RUB, account.getCurrency());
        assertEquals(accountStatus, account.getStatus());

        assertEquals(
                Instant.parse("2025-03-12T14:30:00Z"),
                account.getOpenedAt()
        );

        assertEquals(expectedClosedAt, account.getClosedAt());

        assertNotNull(account.getClient());
        assertEquals(1L, account.getClient().getId());
        assertEquals("Test Client", account.getClient().getFullName());
        assertEquals("123456789", account.getClient().getPhone());

        assertEquals(
                Instant.parse("2025-01-01T10:00:00Z"),
                account.getClient().getCreatedAt()
        );
    }
}