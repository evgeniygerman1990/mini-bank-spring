package german.dev.service;

import german.dev.domain.Account;
import german.dev.dto.AccountResponse;
import german.dev.dto.AccountTransferHistoryResponse;
import german.dev.dto.ClientAccountsReportResponse;
import german.dev.dto.ClientBalanceSummaryResponse;
import german.dev.dto.RichClientResponse;
import german.dev.exception.AccountNotFoundException;
import german.dev.mapper.AccountMapper;
import german.dev.repository.AccountRepository;
import german.dev.repository.TransferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final AccountMapper accountMapper;

    public ClientAccountsReportResponse getClientAccountsReport(Long clientId) {
        List<Account> accounts = accountRepository.findAllByClientId(clientId);
        String clientName = accounts.isEmpty()
                ? null
                : accounts.getFirst().getClient().getFullName();

        return new ClientAccountsReportResponse(
                clientId,
                clientName,
                accounts.stream().map(accountMapper::toResponse).toList()
        );
    }

    @Transactional(readOnly = true)
    public List<AccountTransferHistoryResponse> getAccountTransferHistory(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Счёт не найден"));

        return transferRepository.findByAccountId(account.getId()).stream()
                .map(transfer -> new AccountTransferHistoryResponse(
                        transfer.getId(),
                        transfer.getCreatedAt(),
                        account.getId().equals(transfer.getFromAccount().getId())
                                ? "OUTCOME" : "INCOME",
                        transfer.getFromAccount().getAccountNumber(),
                        transfer.getToAccount().getAccountNumber(),
                        transfer.getAmount(),
                        transfer.getStatus(),
                        transfer.getComment()
                ))
                .toList();
    }

    public List<ClientBalanceSummaryResponse> getClientBalanceSummary() {
        return accountRepository.getClientBalanceSummary().stream()
                .map(summary -> new ClientBalanceSummaryResponse(
                        summary.fullName(),
                        summary.accountCount(),
                        summary.totalBalance(),
                        summary.averageBalance()
                ))
                .toList();
    }

    public List<RichClientResponse> getRichClients(BigDecimal minTotalBalance) {
        return accountRepository.findRichClients(minTotalBalance).stream()
                .map(client -> new RichClientResponse(
                        client.fullName(),
                        client.accountCount(),
                        client.totalBalance(),
                        client.averageBalance()
                ))
                .toList();
    }

    public List<AccountResponse> getAccountsWithTransfers() {
        return accountRepository.findAccountsWithTransfers().stream()
                .map(accountMapper::toResponse)
                .toList();
    }
}
