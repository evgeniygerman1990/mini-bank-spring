package german.dev.mapper;

import german.dev.domain.Transfer;
import german.dev.dto.TransferResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Component
public final class TransferMapper {

    public TransferResponse toResponse(Transfer transfer) {
        return new TransferResponse(
                transfer.getId(),
                transfer.getFromAccount().getAccountNumber(),
                transfer.getToAccount().getAccountNumber(),
                transfer.getAmount(),
                transfer.getStatus(),
                transfer.getComment(),
                LocalDateTime.ofInstant(transfer.getCreatedAt(), ZoneOffset.UTC)
        );
    }
}
