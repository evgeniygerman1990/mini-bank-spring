package german.dev.service;

import german.dev.domain.Transfer;
import german.dev.domain.TransferStatus;
import german.dev.dto.TransferResponse;
import german.dev.mapper.TransferMapper;
import german.dev.repository.TransferRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferQueryServiceTest {

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private TransferMapper transferMapper;

    @Mock
    private Transfer transfer;

    @Mock
    private Transfer anotherTransfer;

    @InjectMocks
    private TransferQueryService transferQueryService;

    private final TransferResponse response = new TransferResponse(
            1L,
            "001",
            "002",
            new BigDecimal("100.00"),
            TransferStatus.SUCCESS,
            "Тест",
            LocalDateTime.of(2026, 12, 18, 10, 0)
    );

    @Test
    void shouldFindTransfersByAccountId() {
        when(transferRepository.findByAccountId(1L))
                .thenReturn(List.of(transfer));

        when(transferMapper.toResponse(transfer))
                .thenReturn(response);

        assertEquals(
                List.of(response),
                transferQueryService.findByAccountId(1L)
        );
    }

    @Test
    void shouldFindOutgoingTransfers() {
        when(transferRepository.findOutgoingTransfers(1L))
                .thenReturn(List.of(transfer));

        when(transferMapper.toResponse(transfer))
                .thenReturn(response);

        assertEquals(
                List.of(response),
                transferQueryService.findOutgoingTransfers(1L)
        );
    }

    @Test
    void shouldFindIncomingTransfers() {
        when(transferRepository.findIncomingTransfers(1L))
                .thenReturn(List.of(transfer));

        when(transferMapper.toResponse(transfer))
                .thenReturn(response);

        assertEquals(
                List.of(response),
                transferQueryService.findIncomingTransfers(1L)
        );
    }

    @Test
    void shouldFindSuccessfulTransfers() {
        when(transferRepository.findSuccessfulTransfers())
                .thenReturn(List.of(transfer));

        when(transferMapper.toResponse(transfer))
                .thenReturn(response);

        assertEquals(
                List.of(response),
                transferQueryService.findSuccessfulTransfers()
        );
    }

    @Test
    void shouldFindTransfersWithoutComment() {
        when(transferRepository.findTransfersWithoutComment())
                .thenReturn(List.of(transfer));

        when(transferMapper.toResponse(transfer))
                .thenReturn(response);

        assertEquals(
                List.of(response),
                transferQueryService.findTransfersWithoutComment()
        );
    }

    @Test
    void shouldFindLargeTransfers() {
        BigDecimal minAmount = new BigDecimal("50");

        when(transferRepository.findLargeTransfers(minAmount))
                .thenReturn(List.of(transfer));

        when(transferMapper.toResponse(transfer))
                .thenReturn(response);

        assertEquals(
                List.of(response),
                transferQueryService.findLargeTransfers(minAmount)
        );
    }

    @Test
    void shouldReturnEmptyListWhenTransfersAreMissing() {
        when(transferRepository.findByAccountId(1L))
                .thenReturn(List.of());

        assertTrue(
                transferQueryService.findByAccountId(1L).isEmpty()
        );

        verifyNoInteractions(transferMapper);
    }

    @Test
    void shouldPreserveTransferOrder() {
        TransferResponse anotherResponse = new TransferResponse(
                2L,
                "002",
                "001",
                new BigDecimal("200.00"),
                TransferStatus.SUCCESS,
                null,
                LocalDateTime.of(2026, 12, 18, 9, 0)
        );

        when(transferRepository.findByAccountId(1L))
                .thenReturn(List.of(transfer, anotherTransfer));

        when(transferMapper.toResponse(transfer))
                .thenReturn(response);

        when(transferMapper.toResponse(anotherTransfer))
                .thenReturn(anotherResponse);

        assertEquals(
                List.of(response, anotherResponse),
                transferQueryService.findByAccountId(1L)
        );
    }
}