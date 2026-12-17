package german.dev.controller;

import german.dev.dto.AccountResponse;
import german.dev.dto.AccountTransferHistoryResponse;
import german.dev.dto.ClientAccountsReportResponse;
import german.dev.dto.ClientBalanceSummaryResponse;
import german.dev.dto.RichClientResponse;
import german.dev.service.ReportService;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/clients/{clientId}/accounts")
    public ClientAccountsReportResponse getClientAccountsReport(@PathVariable("clientId") Long clientId) {
        log.debug("Запрос отчёта по счетам клиента");
        return reportService.getClientAccountsReport(clientId);
    }

    @GetMapping("/accounts/{accountNumber}/history")
    public List<AccountTransferHistoryResponse> getAccountTransferHistory(
            @PathVariable("accountNumber") String accountNumber
    ) {
        log.debug("Запрос истории переводов счёта");
        return reportService.getAccountTransferHistory(accountNumber);
    }

    @GetMapping("/clients/balance-summary")
    public List<ClientBalanceSummaryResponse> getClientBalanceSummary() {
        log.debug("Запрос сводки по балансам");
        return reportService.getClientBalanceSummary();
    }

    @GetMapping("/clients/rich")
    public List<RichClientResponse> getRichClients(
            @RequestParam("minTotalBalance") @PositiveOrZero BigDecimal minTotalBalance
    ) {
        log.debug("Запрос отчёта по порогу суммарного баланса");
        return reportService.getRichClients(minTotalBalance);
    }

    @GetMapping("/accounts/with-transfers")
    public List<AccountResponse> getAccountsWithTransfers() {
        log.debug("Запрос отчёта по счетам с переводами");
        return reportService.getAccountsWithTransfers();
    }
}
