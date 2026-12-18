package german.dev.mapper;

import german.dev.domain.Account;
import german.dev.domain.Client;
import german.dev.domain.Currency;
import german.dev.domain.Transfer;
import german.dev.domain.TransferStatus;
import german.dev.dto.TransferResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TransferMapperTest {

    private final TransferMapper transferMapper = new TransferMapper();

    private final Client client = new Client("Test Client", "123456789");

    private final Account fromAccount = new Account(
            "001", Currency.RUB, client
    );

    private final Account toAccount = new Account(
            "002", Currency.RUB, client
    );

    @Test
    void shouldMapSuccessfulTransfer() {
        Transfer transfer = Transfer.fromDatabaseBuilder()
                .id(10L)
                .fromAccount(fromAccount)
                .toAccount(toAccount)
                .amount(new BigDecimal("500.50"))
                .status(TransferStatus.SUCCESS)
                .comment("Test transfer")
                .createdAt(Instant.parse("2026-01-15T10:30:00Z"))
                .build();

        TransferResponse result = transferMapper.toResponse(transfer);

        TransferResponse expected = new TransferResponse(
                10L,
                "001",
                "002",
                new BigDecimal("500.50"),
                TransferStatus.SUCCESS,
                "Test transfer",
                LocalDateTime.of(2026, 1, 15, 10, 30)
        );

        assertEquals(expected, result);
    }

    @Test
    void shouldMapTransferWithoutComment() {
        Transfer transfer = Transfer.fromDatabaseBuilder()
                .id(11L)
                .fromAccount(fromAccount)
                .toAccount(toAccount)
                .amount(new BigDecimal("100"))
                .status(TransferStatus.SUCCESS)
                .createdAt(Instant.parse("2026-01-15T11:00:00Z"))
                .build();

        TransferResponse result = transferMapper.toResponse(transfer);

        assertNull(result.comment());
    }

    @Test
    void shouldPreserveFailedTransferStatus() {
        Transfer transfer = Transfer.fromDatabaseBuilder()
                .id(12L)
                .fromAccount(fromAccount)
                .toAccount(toAccount)
                .amount(new BigDecimal("200"))
                .status(TransferStatus.FAILED)
                .createdAt(Instant.parse("2026-01-15T12:00:00Z"))
                .build();

        TransferResponse result = transferMapper.toResponse(transfer);

        assertEquals(TransferStatus.FAILED, result.status());
    }
}
