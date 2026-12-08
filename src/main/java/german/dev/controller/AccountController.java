package german.dev.controller;

import german.dev.domain.Account;
import german.dev.domain.Currency;
import german.dev.dto.AccountResponse;
import german.dev.mapper.AccountMapper;
import german.dev.service.AccountService;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.web.bind.annotation.*;
import german.dev.dto.UpdateAccountStatusRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/id/{id}")
    public AccountResponse findById(@PathVariable("id") Long id) {
        return AccountMapper.toResponse(accountService.findById(id));
    }

    @GetMapping("/{accountNumber}")
    public AccountResponse findByAccountNumber(
            @PathVariable("accountNumber") String accountNumber
    ) {
        return AccountMapper.toResponse(accountService.findByAccountNumber(accountNumber));
    }

    @PatchMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateAccountStatusRequest request
    ) {
        accountService.updateStatus(id, request.status());
    }

    @GetMapping("/active")
    public List<AccountResponse> findActiveAccounts() {
        return accountService.findActiveAccounts().stream()
                .map(AccountMapper::toResponse)
                .toList();
    }

    @GetMapping("/blocked")
    public List<AccountResponse> findBlockedAccounts() {
        return accountService.findBlockedAccounts().stream()
                .map(AccountMapper::toResponse)
                .toList();
    }

    @GetMapping("/client/{clientId}")
    public List<AccountResponse> findAllByClientId(@PathVariable("clientId") Long clientId) {
        return accountService.findAllByClientId(clientId).stream()
                .map(AccountMapper::toResponse)
                .toList();
    }

    @GetMapping
    public List<AccountResponse> findAccountByCurrency(@RequestParam("currency") Currency currency) {
        return accountService.findAccountsByCurrency(currency).stream()
                .map(AccountMapper::toResponse)
                .toList();
    }

    @GetMapping("/search")
    public  List<AccountResponse> findAccountsWithBalanceGreaterThan(@RequestParam("minBalance") @PositiveOrZero BigDecimal minBalance) {
        return accountService.findAccountsWithBalanceGreaterThan(minBalance).stream()
                .map(AccountMapper::toResponse)
                .toList();
    }
}
