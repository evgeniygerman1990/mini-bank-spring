package german.dev.controller;

import german.dev.domain.Currency;
import german.dev.dto.AccountResponse;
import german.dev.dto.UpdateAccountStatusRequest;
import german.dev.mapper.AccountMapper;
import german.dev.service.AccountService;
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
public class AccountController {

    private final AccountService accountService;
    private final AccountMapper accountMapper;

    @GetMapping("/id/{id}")
    public AccountResponse findById(@PathVariable("id") Long id) {
        log.debug("Запрос счёта по ID");
        return accountMapper.toResponse(accountService.findById(id));
    }

    @GetMapping("/{accountNumber}")
    public AccountResponse findByAccountNumber(
            @PathVariable("accountNumber") String accountNumber
    ) {
        log.debug("Запрос счёта по номеру");
        return accountMapper.toResponse(accountService.findByAccountNumber(accountNumber));
    }

    @PatchMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateAccountStatusRequest request
    ) {
        log.debug("Запрос изменения статуса счёта");
        accountService.updateStatus(id, request.status());
    }

    @GetMapping("/active")
    public List<AccountResponse> findActiveAccounts() {
        log.debug("Запрос активных счетов");
        return accountService.findActiveAccounts().stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @GetMapping("/blocked")
    public List<AccountResponse> findBlockedAccounts() {
        log.debug("Запрос заблокированных счетов");
        return accountService.findBlockedAccounts().stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @GetMapping("/client/{clientId}")
    public List<AccountResponse> findAllByClientId(@PathVariable("clientId") Long clientId) {
        log.debug("Запрос счетов клиента");
        return accountService.findAllByClientId(clientId).stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @GetMapping
    public List<AccountResponse> findAccountByCurrency(@RequestParam("currency") Currency currency) {
        log.debug("Запрос счетов по валюте");
        return accountService.findAccountsByCurrency(currency).stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @GetMapping("/search")
    public  List<AccountResponse> findAccountsWithBalanceGreaterThan(@RequestParam("minBalance") @PositiveOrZero BigDecimal minBalance) {
        log.debug("Запрос счетов по минимальному балансу");
        return accountService.findAccountsWithBalanceGreaterThan(minBalance).stream()
                .map(accountMapper::toResponse)
                .toList();
    }
}
