package german.dev.service;

import german.dev.dto.TransferResponse;
import german.dev.mapper.TransferMapper;
import german.dev.repository.TransferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransferQueryService {

    private final TransferRepository transferRepository;
    private final TransferMapper transferMapper;

    public List<TransferResponse> findByAccountId(Long accountId) {
        return transferRepository.findByAccountId(accountId).stream()
                .map(transferMapper::toResponse)
                .toList();
    }

    public List<TransferResponse> findOutgoingTransfers(Long accountId) {
        return transferRepository.findOutgoingTransfers(accountId).stream()
                .map(transferMapper::toResponse)
                .toList();
    }

    public List<TransferResponse> findIncomingTransfers(Long accountId) {
        return transferRepository.findIncomingTransfers(accountId).stream()
                .map(transferMapper::toResponse)
                .toList();
    }

    public List<TransferResponse> findSuccessfulTransfers() {
        return transferRepository.findSuccessfulTransfers().stream()
                .map(transferMapper::toResponse)
                .toList();
    }

    public List<TransferResponse> findTransfersWithoutComment() {
        return transferRepository.findTransfersWithoutComment().stream()
                .map(transferMapper::toResponse)
                .toList();
    }

    public List<TransferResponse> findLargeTransfers(BigDecimal minAmount) {
        return transferRepository.findLargeTransfers(minAmount).stream()
                .map(transferMapper::toResponse)
                .toList();
    }
}
