package german.dev.dao.jdbc;

import german.dev.config.PersistenceModes;
import german.dev.dao.jdbc.mapper.TransferRowMapper;
import german.dev.domain.Transfer;
import german.dev.repository.TransferRepository;
import german.dev.util.QueryLoader;
import german.dev.validation.TransferValidator;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcOperations;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Repository
@Profile(PersistenceModes.JDBC)
public class TransferDao implements TransferRepository {

    private final NamedParameterJdbcOperations namedParameterJdbcOperations;
    private final TransferValidator transferValidator;
    private final TransferRowMapper transferRowMapper;
    private final String findByAccountIdSql;
    private final String findOutgoingTransfersSql;
    private final String findIncomingTransfersSql;
    private final String findSuccessfulTransfersSql;
    private final String findTransfersWithoutCommentSql;
    private final String findLargeTransfersSql;
    private final String getTotalOutgoingAmountSql;
    private final String getTotalIncomingAmountSql;
    private final String saveSql;

    public TransferDao(DataSource dataSource, TransferValidator transferValidator,
                       NamedParameterJdbcOperations namedParameterJdbcOperations,
                       TransferRowMapper transferRowMapper, QueryLoader queryLoader) {
        if (dataSource == null) {
            throw new IllegalArgumentException("DataSource не может быть null");
        }
        this.transferValidator = transferValidator;
        this.namedParameterJdbcOperations = namedParameterJdbcOperations;
        this.transferRowMapper = transferRowMapper;
        this.findByAccountIdSql = queryLoader.load("sql/transfers/find_by_account_id.sql");
        this.findOutgoingTransfersSql = queryLoader.load("sql/transfers/find_outgoing_transfers.sql");
        this.findIncomingTransfersSql = queryLoader.load("sql/transfers/find_incoming_transfers.sql");
        this.findSuccessfulTransfersSql = queryLoader.load("sql/transfers/find_successful_transfers.sql");
        this.findTransfersWithoutCommentSql = queryLoader.load("sql/transfers/find_transfers_without_comment.sql");
        this.findLargeTransfersSql = queryLoader.load("sql/transfers/find_large_transfers.sql");
        this.getTotalOutgoingAmountSql = queryLoader.load("sql/transfers/get_total_outgoing_amount.sql");
        this.getTotalIncomingAmountSql = queryLoader.load("sql/transfers/get_total_incoming_amount.sql");
        this.saveSql = queryLoader.load("sql/transfers/save.sql");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Transfer save(Transfer transfer) {
        transferValidator.validateForSave(transfer);

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("fromAccountId", transfer.getFromAccount().getId())
                .addValue("toAccountId", transfer.getToAccount().getId())
                .addValue("amount", transfer.getAmount())
                .addValue("status", transfer.getStatus().name())
                .addValue("comment", transfer.getComment(), Types.VARCHAR);
        return namedParameterJdbcOperations.queryForObject(
                saveSql,
                params,
                (rs, rowNum) -> {
                    long generatedId = rs.getLong("id");
                    Instant createdAt = rs.getObject(
                            "created_at", OffsetDateTime.class
                    ).toInstant();

                    transfer.assignGeneratedId(generatedId);
                    transfer.assignCreatedAt(createdAt);

                    return transfer;
                }
        );
    }

    @Override
    public List<Transfer> findByAccountId(Long accountId) {
        return namedParameterJdbcOperations.query(findByAccountIdSql, Map.of("accountId", accountId), transferRowMapper);
    }

    @Override
    public List<Transfer> findOutgoingTransfers(Long accountId) {
        return namedParameterJdbcOperations.query(findOutgoingTransfersSql, Map.of("accountId", accountId), transferRowMapper);
    }

    @Override
    public List<Transfer> findIncomingTransfers(Long accountId) {
        return namedParameterJdbcOperations.query(findIncomingTransfersSql, Map.of("accountId", accountId), transferRowMapper);
    }

    @Override
    public List<Transfer> findSuccessfulTransfers() {
        return namedParameterJdbcOperations.query(findSuccessfulTransfersSql, Map.of(), transferRowMapper);
    }

    @Override
    public BigDecimal getTotalOutgoingAmount(Long accountId) {
        return namedParameterJdbcOperations.queryForObject(getTotalOutgoingAmountSql, Map.of("accountId", accountId), BigDecimal.class);
    }

    @Override
    public BigDecimal getTotalIncomingAmount(Long accountId) {
        return namedParameterJdbcOperations.queryForObject(getTotalIncomingAmountSql, Map.of("accountId", accountId), BigDecimal.class);
    }

    @Override
    public List<Transfer> findTransfersWithoutComment() {
        return namedParameterJdbcOperations.query(findTransfersWithoutCommentSql, Map.of(), transferRowMapper);
    }

    @Override
    public List<Transfer> findLargeTransfers(BigDecimal minAmount) {
        return namedParameterJdbcOperations.query(findLargeTransfersSql, Map.of("minAmount", minAmount), transferRowMapper);
    }
}
