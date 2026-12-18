package german.dev.service;

import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Client;
import german.dev.domain.Currency;
import german.dev.domain.Transfer;
import german.dev.domain.TransferStatus;
import german.dev.dto.AccountResponse;
import german.dev.dto.AccountTransferHistoryResponse;
import german.dev.dto.ClientAccountsReportResponse;
import german.dev.dto.ClientBalanceSummaryResponse;
import german.dev.dto.RichClientResponse;
import german.dev.exception.AccountNotFoundException;
import german.dev.mapper.AccountMapper;
import german.dev.repository.AccountRepository;
import german.dev.repository.TransferRepository;
import german.dev.repository.dto.ClientBalanceSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private AccountMapper accountMapper;

    @InjectMocks
    private ReportService reportService;

    private static final Instant TIMESTAMP =
            Instant.parse("2026-12-18T10:00:00Z");

    private Account account;
    private Account anotherAccount;
    private AccountResponse accountResponse;

    @BeforeEach
    void setUp() {
        Client client = Client.fromDatabaseBuilder()
                .id(1L)
                .fullName("Test Client")
                .phone("999999")
                .createdAt(TIMESTAMP)
                .build();

        account = createAccount(1L, "001", client);
        anotherAccount = createAccount(2L, "002", client);

        accountResponse = new AccountResponse(
                1L,
                1L,
                "Test Client",
                "001",
                "RUB",
                new BigDecimal("1000.00"),
                AccountStatus.ACTIVE,
                LocalDateTime.ofInstant(TIMESTAMP, ZoneOffset.UTC),
                null
        );
    }

    private Account createAccount(Long id, String number, Client client) {
        return Account.fromDatabaseBuilder()
                .id(id)
                .accountNumber(number)
                .currency(Currency.RUB)
                .balance(new BigDecimal("1000.00"))
                .status(AccountStatus.ACTIVE)
                .openedAt(TIMESTAMP)
                .client(client)
                .build();
    }

    @Test
    void shouldGenerateClientAccountsReport() {
        when(accountRepository.findAllByClientId(1L))
                .thenReturn(List.of(account));

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);

        assertEquals(
                new ClientAccountsReportResponse(
                        1L, "Test Client", List.of(accountResponse)
                ),
                reportService.getClientAccountsReport(1L)
        );
    }

    @Test
    void shouldGenerateEmptyReportForClientWithoutAccounts() {
        when(accountRepository.findAllByClientId(1L))
                .thenReturn(List.of());

        assertEquals(
                new ClientAccountsReportResponse(1L, null, List.of()),
                reportService.getClientAccountsReport(1L)
        );

        verifyNoInteractions(accountMapper);
    }

    @Test
    void shouldGenerateAccountTransferHistory() {
        Transfer outgoingTransfer = Transfer.fromDatabaseBuilder()
                .id(10L)
                .fromAccount(account)
                .toAccount(anotherAccount)
                .amount(new BigDecimal("100.00"))
                .status(TransferStatus.SUCCESS)
                .comment("Исходящий перевод")
                .createdAt(TIMESTAMP)
                .build();

        Transfer incomingTransfer = Transfer.fromDatabaseBuilder()
                .id(11L)
                .fromAccount(anotherAccount)
                .toAccount(account)
                .amount(new BigDecimal("200.00"))
                .status(TransferStatus.SUCCESS)
                .createdAt(TIMESTAMP)
                .build();

        when(accountRepository.findByAccountNumber("001"))
                .thenReturn(Optional.of(account));

        when(transferRepository.findByAccountId(1L))
                .thenReturn(List.of(outgoingTransfer, incomingTransfer));

        List<AccountTransferHistoryResponse> expected = List.of(
                new AccountTransferHistoryResponse(
                        10L, TIMESTAMP, "OUTCOME", "001", "002",
                        new BigDecimal("100.00"),
                        TransferStatus.SUCCESS, "Исходящий перевод"
                ),
                new AccountTransferHistoryResponse(
                        11L, TIMESTAMP, "INCOME", "002", "001",
                        new BigDecimal("200.00"),
                        TransferStatus.SUCCESS, null
                )
        );

        assertEquals(
                expected,
                reportService.getAccountTransferHistory("001")
        );
    }

    @Test
    void shouldRejectHistoryRequestForMissingAccount() {
        when(accountRepository.findByAccountNumber("999"))
                .thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () ->
                reportService.getAccountTransferHistory("999"));

        verifyNoInteractions(transferRepository);
    }

    @Test
    void shouldReturnEmptyHistoryWhenTransfersAreMissing() {
        when(accountRepository.findByAccountNumber("001"))
                .thenReturn(Optional.of(account));

        when(transferRepository.findByAccountId(1L))
                .thenReturn(List.of());

        assertEquals(
                List.of(),
                reportService.getAccountTransferHistory("001")
        );
    }

    @Test
    void shouldGenerateClientBalanceSummary() {
        BigDecimal total = new BigDecimal("2000.00");
        BigDecimal average = new BigDecimal("1000.00");

        when(accountRepository.getClientBalanceSummary())
                .thenReturn(List.of(new ClientBalanceSummary(
                        "Test Client", 2L, total, average
                )));

        assertEquals(
                List.of(new ClientBalanceSummaryResponse(
                        "Test Client", 2L, total, average
                )),
                reportService.getClientBalanceSummary()
        );
    }

    @Test
    void shouldGenerateRichClientsReport() {
        BigDecimal threshold = new BigDecimal("1000.00");
        BigDecimal total = new BigDecimal("2000.00");
        BigDecimal average = new BigDecimal("1000.00");

        when(accountRepository.findRichClients(threshold))
                .thenReturn(List.of(new ClientBalanceSummary(
                        "Test Client", 2L, total, average
                )));

        assertEquals(
                List.of(new RichClientResponse(
                        "Test Client", 2L, total, average
                )),
                reportService.getRichClients(threshold)
        );
    }

    @Test
    void shouldFindAccountsWithTransfers() {
        when(accountRepository.findAccountsWithTransfers())
                .thenReturn(List.of(account));

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);

        assertEquals(
                List.of(accountResponse),
                reportService.getAccountsWithTransfers()
        );
    }
}