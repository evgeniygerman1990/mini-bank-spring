package german.dev.dao.jdbc.mapper;

import german.dev.config.PersistenceModes;
import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Client;
import german.dev.domain.Currency;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;

@Component
@Profile(PersistenceModes.JDBC)
public class AccountRowMapper implements RowMapper<Account> {

    @Override
    public Account mapRow(ResultSet rs, int rowNum) throws SQLException {
        long accountId = rs.getLong("id");
        String accountNumberFromDb = rs.getString("account_number");
        BigDecimal balance = rs.getBigDecimal("balance");
        Currency currency = Currency.valueOf(rs.getString("currency"));
        AccountStatus accountStatus = AccountStatus.valueOf(rs.getString("status"));
        Instant openedAt = rs.getObject("opened_at", OffsetDateTime.class).toInstant();
        OffsetDateTime closedDate = rs.getObject("closed_at", OffsetDateTime.class);
        Instant closedAt = null;
        if (closedDate != null) {
            closedAt = closedDate.toInstant();
        }
        long clientId = rs.getLong("client_id_result");
        String fullName = rs.getString("full_name");
        String phone = rs.getString("phone");
        Instant createdAt = rs.getObject("client_created_at", OffsetDateTime.class).toInstant();
        Client client = Client.fromDatabaseBuilder()
                .id(clientId)
                .fullName(fullName)
                .phone(phone)
                .createdAt(createdAt)
                .build();
        return Account.fromDatabaseBuilder()
                .id(accountId)
                .accountNumber(accountNumberFromDb)
                .currency(currency)
                .balance(balance)
                .status(accountStatus)
                .openedAt(openedAt)
                .closedAt(closedAt)
                .client(client)
                .build();
    }
}


