package german.dev.controller;

import german.dev.dto.AccountResponse;
import german.dev.dto.AccountTransferHistoryResponse;
import german.dev.dto.ClientAccountsReportResponse;
import german.dev.dto.ClientBalanceSummaryResponse;
import german.dev.dto.RichClientResponse;
import german.dev.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Отчёты", description = "Формирование банковских отчётов")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/clients/{clientId}/accounts")
    @Operation(summary = "Получение отчёта по счетам клиента")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Отчёт по счетам клиента успешно получен",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            )
    })
    public ClientAccountsReportResponse getClientAccountsReport(
            @Parameter(description = "Идентификатор клиента", example = "1")
            @PathVariable("clientId") Long clientId
    ) {
        log.debug("Запрос отчёта по счетам клиента");
        return reportService.getClientAccountsReport(clientId);
    }

    @GetMapping("/accounts/{accountNumber}/history")
    @Operation(summary = "Получение истории переводов по счёту")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "История переводов успешно получена",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            ),
            @ApiResponse(
                    responseCode = "404",
                    ref = "#/components/responses/NotFound"
            )
    })
    public List<AccountTransferHistoryResponse> getAccountTransferHistory(
            @Parameter(description = "Номер банковского счёта", example = "002")
            @PathVariable("accountNumber") String accountNumber
    ) {
        log.debug("Запрос истории переводов счёта");
        return reportService.getAccountTransferHistory(accountNumber);
    }

    @GetMapping("/clients/balance-summary")
    @Operation(summary = "Получение сводки по балансам клиентов")
    public List<ClientBalanceSummaryResponse> getClientBalanceSummary() {
        log.debug("Запрос сводки по балансам");
        return reportService.getClientBalanceSummary();
    }

    @GetMapping("/clients/rich")
    @Operation(summary = "Получение клиентов с суммарным балансом выше заданного")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Отчёт успешно получен",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            )
    })
    public List<RichClientResponse> getRichClients(
            @Parameter(description = "Минимальный суммарный баланс клиента", example = "50000")
            @RequestParam("minTotalBalance") @PositiveOrZero BigDecimal minTotalBalance
    ) {
        log.debug("Запрос отчёта по порогу суммарного баланса");
        return reportService.getRichClients(minTotalBalance);
    }

    @GetMapping("/accounts/with-transfers")
    @Operation(summary = "Получение счетов, по которым выполнялись переводы")
    public List<AccountResponse> getAccountsWithTransfers() {
        log.debug("Запрос отчёта по счетам с переводами");
        return reportService.getAccountsWithTransfers();
    }
}
