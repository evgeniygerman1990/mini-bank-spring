package german.dev.dao.jdbc.mapper;

import german.dev.config.PersistenceModes;
import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Client;
import german.dev.domain.Currency;
import german.dev.domain.Transfer;
import german.dev.domain.TransferStatus;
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
public class TransferRowMapper implements RowMapper<Transfer> {

    @Override
    public Transfer mapRow(ResultSet rs, int rowNum) throws SQLException {
        Account fromAccount = mapAccount(rs, "from_");
        Account toAccount = mapAccount(rs, "to_");

        long transferId = rs.getLong("id");
        BigDecimal transferAmount = rs.getBigDecimal("amount");
        TransferStatus transferStatus = TransferStatus.valueOf(rs.getString("status"));
        String transferComment = rs.getString("comment");
        Instant transferCreatedAt = rs.getObject(
                "created_at", OffsetDateTime.class
        ).toInstant();

        return Transfer.fromDatabaseBuilder()
                .id(transferId)
                .fromAccount(fromAccount)
                .toAccount(toAccount)
                .amount(transferAmount)
                .status(transferStatus)
                .comment(transferComment)
                .createdAt(transferCreatedAt)
                .build();
    }

    private Account mapAccount(ResultSet rs, String prefix) throws SQLException {
        long clientId = rs.getLong(prefix + "client_id");
        String clientName = rs.getString(prefix + "client_name");
        String clientPhone = rs.getString(prefix + "client_phone");
        Instant clientCreatedAt = rs.getObject(
                prefix + "client_created_at", OffsetDateTime.class
        ).toInstant();

        Client client = Client.fromDatabaseBuilder()
                .id(clientId)
                .fullName(clientName)
                .phone(clientPhone)
                .createdAt(clientCreatedAt)
                .build();

        long accountId = rs.getLong(prefix + "account_id");
        String accountNumber = rs.getString(prefix + "account_number");
        Currency currency = Currency.valueOf(rs.getString(prefix + "currency"));
        BigDecimal balance = rs.getBigDecimal(prefix + "balance");
        AccountStatus status = AccountStatus.valueOf(rs.getString(prefix + "status"));
        Instant openedAt = rs.getObject(
                prefix + "opened_at", OffsetDateTime.class
        ).toInstant();

        OffsetDateTime closedDateTime = rs.getObject(
                prefix + "closed_at", OffsetDateTime.class
        );
        Instant closedAt = closedDateTime == null
                ? null
                : closedDateTime.toInstant();

        return Account.fromDatabaseBuilder()
                .id(accountId)
                .accountNumber(accountNumber)
                .currency(currency)
                .balance(balance)
                .status(status)
                .openedAt(openedAt)
                .closedAt(closedAt)
                .client(client)
                .build();
    }
}
