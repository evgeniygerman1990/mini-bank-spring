package german.dev.controller;

import german.dev.dto.*;
import german.dev.service.ReportService;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import german.dev.dto.AccountResponse;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/clients/{clientId}/accounts")
    public ClientAccountsReportResponse getClientAccountsReport(@PathVariable("clientId") Long clientId) {
        return reportService.getClientAccountsReport(clientId);
    }

    @GetMapping("/accounts/{accountNumber}/history")
    public List<AccountTransferHistoryResponse> getAccountTransferHistory(
            @PathVariable("accountNumber") String accountNumber
    ) {
        return reportService.getAccountTransferHistory(accountNumber);
    }

    @GetMapping("/clients/balance-summary")
    public List<ClientBalanceSummaryResponse> getClientBalanceSummary() {
        return reportService.getClientBalanceSummary();
    }

    @GetMapping("/clients/rich")
    public List<RichClientResponse> getRichClients(
            @RequestParam("minTotalBalance") @PositiveOrZero BigDecimal minTotalBalance
    ) {
        return reportService.getRichClients(minTotalBalance);
    }

    @GetMapping("/accounts/with-transfers")
    public List<AccountResponse> getAccountsWithTransfers() {
        return reportService.getAccountsWithTransfers();
    }
}
