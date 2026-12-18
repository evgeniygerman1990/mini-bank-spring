package german.dev.dao.jdbc.mapper;

import german.dev.repository.dto.ClientBalanceSummary;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientBalanceSummaryRowMapperTest {

    @Mock
    private ResultSet resultSet;

    private final ClientBalanceSummaryRowMapper rowMapper =
            new ClientBalanceSummaryRowMapper();

    private static Stream<Arguments> balanceSummaryScenarios() {
        return Stream.of(
                Arguments.of(
                        "Test Client",
                        3L,
                        new BigDecimal("1500.75"),
                        new BigDecimal("500.25")
                ),
                Arguments.of(
                        "Another Client",
                        1L,
                        new BigDecimal("0.00"),
                        new BigDecimal("0.00")
                )
        );
    }

    @ParameterizedTest
    @MethodSource("balanceSummaryScenarios")
    void shouldMapClientBalanceSummary(
            String fullName,
            long accountCount,
            BigDecimal totalBalance,
            BigDecimal averageBalance
    ) throws SQLException {

        when(resultSet.getString("full_name"))
                .thenReturn(fullName);

        when(resultSet.getLong("account_count"))
                .thenReturn(accountCount);

        when(resultSet.getBigDecimal("total_balance"))
                .thenReturn(totalBalance);

        when(resultSet.getBigDecimal("average_balance"))
                .thenReturn(averageBalance);

        ClientBalanceSummary result = rowMapper.mapRow(resultSet, 0);

        ClientBalanceSummary expected = new ClientBalanceSummary(
                fullName,
                accountCount,
                totalBalance,
                averageBalance
        );

        assertEquals(expected, result);
    }
}