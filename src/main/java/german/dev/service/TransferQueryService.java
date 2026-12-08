package german.dev.service;

import german.dev.domain.Transfer;
import german.dev.dto.TransferResponse;
import german.dev.mapper.TransferMapper;
import german.dev.repository.TransferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class TransferQueryService {

    private final TransferRepository transferRepository;

    public TransferQueryService(TransferRepository transferRepository) {
        this.transferRepository = transferRepository;
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> findByAccountId(Long accountId) {
        return transferRepository.findByAccountId(accountId).stream()
                .map(TransferMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> findOutgoingTransfers(Long accountId) {
        return transferRepository.findOutgoingTransfers(accountId).stream()
                .map(TransferMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> findIncomingTransfers(Long accountId) {
        return transferRepository.findIncomingTransfers(accountId).stream()
                .map(TransferMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> findSuccessfulTransfers() {
        return transferRepository.findSuccessfulTransfers().stream()
                .map(TransferMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> findTransfersWithoutComment() {
        return transferRepository.findTransfersWithoutComment().stream()
                .map(TransferMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> findLargeTransfers(BigDecimal minAmount) {
        return transferRepository.findLargeTransfers(minAmount).stream()
                .map(TransferMapper::toResponse)
                .toList();
    }
}
