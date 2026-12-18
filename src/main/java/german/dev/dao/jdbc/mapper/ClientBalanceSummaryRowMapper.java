package german.dev.dao.jdbc.mapper;

import german.dev.config.PersistenceModes;
import german.dev.repository.dto.ClientBalanceSummary;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;

@Component
@Profile(PersistenceModes.JDBC)
public class ClientBalanceSummaryRowMapper implements RowMapper<ClientBalanceSummary> {

    @Override
    public ClientBalanceSummary mapRow(ResultSet rs, int rowNum) throws SQLException {
        String fullName = rs.getString("full_name");
        long accountCount = rs.getLong("account_count");
        BigDecimal totalBalance = rs.getBigDecimal("total_balance");
        BigDecimal averageBalance = rs.getBigDecimal("average_balance");
        return new ClientBalanceSummary(fullName, accountCount, totalBalance, averageBalance);
    }
}
