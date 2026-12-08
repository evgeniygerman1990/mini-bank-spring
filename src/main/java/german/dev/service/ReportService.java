package german.dev.service;

import german.dev.domain.Transfer;
import german.dev.dto.*;
import german.dev.exception.AccountNotFoundException;
import german.dev.mapper.AccountMapper;
import german.dev.repository.AccountRepository;
import german.dev.domain.Account;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import german.dev.repository.TransferRepository;
import german.dev.repository.dto.ClientBalanceSummary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import german.dev.dto.AccountResponse;

@Slf4j
@Service
public class ReportService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final AccountMapper accountMapper;

    public ReportService(AccountRepository accountRepository, TransferRepository transferRepository,
                         AccountMapper accountMapper) {
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
        this.accountMapper = accountMapper;
    }

    public void printClientAccountsReport(Long clientId) {
        if(clientId == null) {
            throw new IllegalArgumentException("ID клиента не может быть null");
        }
        List<Account> accounts = accountRepository.findAllByClientId(clientId);
        if(accounts.isEmpty()) {
            System.out.println("У клиента нет счетов");
            return;
        }
        String clientName = accounts.getFirst().getClient().getFullName();
        System.out.println("Клиент: " + clientName);
        for(Account account : accounts) {
            System.out.println("Номер счёта: " + account.getAccountNumber());
            System.out.println("Валюта: " + account.getCurrency());
            System.out.println("Баланс: " + formatMoney(account.getBalance()));
            System.out.println("Статус: " + account.getStatus());
            System.out.println();
        }
    }

    public void printAccountTransferHistory(String accountNumber) {
        if(accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Номер счёта не может быть null или пустой строкой");
        }
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Счёт не найден"));
        List<Transfer> transfers = transferRepository.findByAccountId(account.getId());
        if(transfers.isEmpty()) {
            System.out.println("По данному счёту переводов нет");
            return;
        }
        for(Transfer transfer : transfers) {
            String operationType;
            if(transfer.getFromAccount().getId().equals(account.getId())) {
                operationType = "OUTCOME";
            } else {
                operationType = "INCOME";
            }
            System.out.println("Дата перевода: " + transfer.getCreatedAt());
            System.out.println("Тип операции: " + operationType);
            System.out.println("Счёт отправителя: " + transfer.getFromAccount().getAccountNumber());
            System.out.println("Счёт получателя: " + transfer.getToAccount().getAccountNumber());
            System.out.println("Сумма перевода: " + formatMoney(transfer.getAmount()));
            System.out.println("Статус перевода: " + transfer.getStatus());
            if(transfer.getComment() == null) {
                System.out.println("Комментарий: отсутствует");
            } else {
                System.out.println("Комментарий: " + transfer.getComment());
            }
            System.out.println();
        }
    }

    public void printClientBalanceSummary() {
        List<ClientBalanceSummary> summaries = accountRepository.getClientBalanceSummary();
        if(summaries.isEmpty()) {
            System.out.println("Данные о клиентах отсутствуют");
            return;
        }
        for (ClientBalanceSummary summary : summaries) {
            System.out.println("ФИО клиента: " + summary.fullName());
            System.out.println("Количество счетов клиента: " + summary.accountCount());
            System.out.println("Сумма денег на всех счетах: " + formatMoney(summary.totalBalance()));
            System.out.println("Средний баланс счёта: " + formatMoney(summary.averageBalance()));
            System.out.println();
        }
    }

    public void printRichClients(BigDecimal minTotalBalance) {
        if(minTotalBalance == null) {
            throw new IllegalArgumentException("Минимальный баланс не может быть null");
        }
        if(minTotalBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Минимальный баланс не может быть отрицательным");
        }
        List<ClientBalanceSummary> richClients = accountRepository.findRichClients(minTotalBalance);
        if(richClients.isEmpty()) {
            System.out.println("Клиенты с указанным балансом не найдены");
            return;
        }
        for(ClientBalanceSummary richClient : richClients) {
            System.out.println("ФИО клиента: " + richClient.fullName());
            System.out.println("Количество счетов клиента: " + richClient.accountCount());
            System.out.println("Сумма денег на всех счетах: " + formatMoney(richClient.totalBalance()));
            System.out.println("Средний баланс счёта: " + formatMoney(richClient.averageBalance()));
            System.out.println();
        }
    }

    public void printAccountsWithTransfers() {
        List<Account> accounts = accountRepository.findAccountsWithTransfers();
        if(accounts.isEmpty()) {
            System.out.println("Счета с переводами не найдены");
            return;
        }
        for (Account account : accounts) {
            System.out.println("Номер счёта: " + account.getAccountNumber());
            System.out.println("Валюта: " + account.getCurrency());
            System.out.println("Баланс: " + formatMoney(account.getBalance()));
            System.out.println("Статус: " + account.getStatus());
            System.out.println();
        }
    }

    @Transactional(readOnly = true)
    public ClientAccountsReportResponse getClientAccountsReport(Long clientId) {
        log.info("Запрошен отчёт по счетам клиента");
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
        log.info("Запрошена история переводов по счёту");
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

    @Transactional(readOnly = true)
    public List<ClientBalanceSummaryResponse> getClientBalanceSummary() {
        log.info("Запрошена сводка балансов клиентов");
        return accountRepository.getClientBalanceSummary().stream()
                .map(summary -> new ClientBalanceSummaryResponse(
                        summary.fullName(),
                        summary.accountCount(),
                        summary.totalBalance(),
                        summary.averageBalance()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RichClientResponse> getRichClients(BigDecimal minTotalBalance) {
        log.info("Запрошен отчёт по клиентам с балансом выше порога");
        return accountRepository.findRichClients(minTotalBalance).stream()
                .map(client -> new RichClientResponse(
                        client.fullName(),
                        client.accountCount(),
                        client.totalBalance(),
                        client.averageBalance()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsWithTransfers() {
        log.info("Запрошен отчёт по счетам с переводами");
        return accountRepository.findAccountsWithTransfers().stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    private String formatMoney(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
