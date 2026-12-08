package german.dev.controller;

import german.dev.dto.TransferRequest;
import german.dev.dto.TransferResponse;
import german.dev.dto.TransferResultResponse;
import german.dev.service.TransferQueryService;
import german.dev.service.TransferService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferService transferService;

    private final TransferQueryService transferQueryService;

    public TransferController(TransferService transferService, TransferQueryService transferQueryService) {
        this.transferService = transferService;
        this.transferQueryService = transferQueryService;
    }

    @PostMapping
    public TransferResultResponse createTransfer(@Valid @RequestBody TransferRequest request) {
        transferService.transfer(
                request.fromAccountNumber(),
                request.toAccountNumber(),
                request.amount(),
                request.comment()
        );
        return new TransferResultResponse("SUCCESS", "Transfer completed successfully");
    }

    @GetMapping("/account/{accountId}")
    public List<TransferResponse> findByAccountId(
            @PathVariable("accountId") Long accountId
    ) {
        return transferQueryService.findByAccountId(accountId);
    }

    @GetMapping("/account/{accountId}/outgoing")
    public List<TransferResponse> findOutgoingTransfers(@PathVariable ("accountId") Long accountId) {
        return transferQueryService.findOutgoingTransfers(accountId);
    }

    @GetMapping("/account/{accountId}/incoming")
    public List<TransferResponse> findIncomingTransfers(@PathVariable ("accountId") Long accountId) {
        return transferQueryService.findIncomingTransfers(accountId);
    }

    @GetMapping("/successful")
    public List<TransferResponse> findSuccessfulTransfers() {
        return transferQueryService.findSuccessfulTransfers();
    }

    @GetMapping("/without-comment")
    public List<TransferResponse> findTransfersWithoutComment() {
        return transferQueryService.findTransfersWithoutComment();
    }

    @GetMapping("/large")
    public List<TransferResponse> findLargeTransfers(@RequestParam("minAmount") @PositiveOrZero BigDecimal minAmount) {
        return transferQueryService.findLargeTransfers(minAmount);
    }
}