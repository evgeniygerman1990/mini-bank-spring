package german.dev.controller;

import german.dev.domain.Currency;
import german.dev.dto.AccountResponse;
import german.dev.dto.UpdateAccountStatusRequest;
import german.dev.mapper.AccountMapper;
import german.dev.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/accounts")
@Tag(name = "Счета", description = "Управление банковскими счетами")
public class AccountController {

    private final AccountService accountService;
    private final AccountMapper accountMapper;

    @GetMapping("/id/{id}")
    @Operation(summary = "Получение счёта по идентификатору")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Счёт успешно получен",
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
    public AccountResponse findById(
            @Parameter(description = "Идентификатор банковского счёта", example = "2")
            @PathVariable("id") Long id
    ) {
        log.debug("Запрос счёта по ID");
        return accountMapper.toResponse(accountService.findById(id));
    }

    @GetMapping("/{accountNumber}")
    @Operation(summary = "Получение счёта по номеру")
    public AccountResponse findByAccountNumber(
            @Parameter(description = "Номер банковского счёта", example = "002")
            @PathVariable("accountNumber") String accountNumber
    ) {
        log.debug("Запрос счёта по номеру");
        return accountMapper.toResponse(accountService.findByAccountNumber(accountNumber));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Изменение статуса банковского счета",
            description = "Изменяет статус счёта с учётом допустимых переходов между статусами")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Статус счёта успешно изменён",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            ),
            @ApiResponse(
                    responseCode = "404",
                    ref = "#/components/responses/NotFound"
            ),
            @ApiResponse(
                    responseCode = "409",
                    ref = "#/components/responses/Conflict"
            )
    })
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateStatus(
            @Parameter(description = "Идентификатор счёта", example = "2")
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateAccountStatusRequest request
    ) {
        log.debug("Запрос изменения статуса счёта");
        accountService.updateStatus(id, request.status());
    }

    @GetMapping("/active")
    @Operation(summary = "Получение списка активных счетов")
    public List<AccountResponse> findActiveAccounts() {
        log.debug("Запрос активных счетов");
        return accountService.findActiveAccounts().stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @GetMapping("/blocked")
    @Operation(summary = "Получение списка заблокированных счетов")
    public List<AccountResponse> findBlockedAccounts() {
        log.debug("Запрос заблокированных счетов");
        return accountService.findBlockedAccounts().stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @GetMapping("/client/{clientId}")
    @Operation(summary = "Получение счетов клиента")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Список счетов клиента успешно получен",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            )
    })
    public List<AccountResponse> findAllByClientId(
            @Parameter(description = "Идентификатор клиента", example = "1")
            @PathVariable("clientId") Long clientId) {
        log.debug("Запрос счетов клиента");
        return accountService.findAllByClientId(clientId).stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @GetMapping
    @Operation(summary = "Получение счетов по валюте")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Список счетов успешно получен",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            )
    })
    public List<AccountResponse> findAccountByCurrency(
            @Parameter(description = "Валюта счёта", example = "RUB")
            @RequestParam("currency") Currency currency) {
        log.debug("Запрос счетов по валюте");
        return accountService.findAccountsByCurrency(currency).stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @GetMapping("/search")
    @Operation(summary = "Поиск счетов с балансом выше заданного")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Список счетов успешно получен",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            )
    })
    public List<AccountResponse> findAccountsWithBalanceGreaterThan(
            @Parameter(description = "Минимальное значение баланса", example = "100000")
            @RequestParam("minBalance") @PositiveOrZero BigDecimal minBalance) {
        log.debug("Запрос счетов по минимальному балансу");
        return accountService.findAccountsWithBalanceGreaterThan(minBalance).stream()
                .map(accountMapper::toResponse)
                .toList();
    }
}
