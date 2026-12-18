package german.dev.controller;

import german.dev.controller.error.GlobalExceptionHandler;
import german.dev.domain.AccountStatus;
import german.dev.domain.TransferStatus;
import german.dev.dto.AccountResponse;
import german.dev.dto.AccountTransferHistoryResponse;
import german.dev.dto.ClientAccountsReportResponse;
import german.dev.dto.ClientBalanceSummaryResponse;
import german.dev.dto.RichClientResponse;
import german.dev.exception.AccountNotFoundException;
import german.dev.service.ReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReportControllerTest {

    private static final String BASE_URL = "/api/v1/reports";

    @Mock
    private ReportService reportService;

    private MockMvc mockMvc;

    private AccountResponse accountResponse;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ReportController(reportService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        accountResponse = new AccountResponse(
                2L,
                1L,
                "Test Client",
                "002",
                "RUB",
                new BigDecimal("1500.50"),
                AccountStatus.ACTIVE,
                LocalDateTime.of(2025, 3, 12, 14, 30),
                null
        );
    }

    @Test
    void shouldReturnClientAccountsReport() throws Exception {
        ClientAccountsReportResponse response =
                new ClientAccountsReportResponse(
                        1L,
                        "Test Client",
                        List.of(accountResponse)
                );

        when(reportService.getClientAccountsReport(1L))
                .thenReturn(response);

        mockMvc.perform(get(BASE_URL + "/clients/1/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value(1))
                .andExpect(jsonPath("$.clientName").value("Test Client"))
                .andExpect(jsonPath("$.accounts.length()").value(1))
                .andExpect(jsonPath("$.accounts[0].accountNumber")
                        .value("002"))
                .andExpect(jsonPath("$.accounts[0].balance")
                        .value(1500.50));

        verify(reportService).getClientAccountsReport(1L);
    }

    @Test
    void shouldReturnClientReportWithoutAccounts() throws Exception {
        when(reportService.getClientAccountsReport(1L))
                .thenReturn(new ClientAccountsReportResponse(
                        1L,
                        null,
                        List.of()
                ));

        mockMvc.perform(get(BASE_URL + "/clients/1/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value(1))
                .andExpect(jsonPath("$.clientName").doesNotExist())
                .andExpect(jsonPath("$.accounts.length()").value(0));

        verify(reportService).getClientAccountsReport(1L);
    }

    @Test
    void shouldReturnAccountTransferHistory() throws Exception {
        AccountTransferHistoryResponse response =
                new AccountTransferHistoryResponse(
                        10L,
                        Instant.parse("2026-01-15T10:30:00Z"),
                        "OUTCOME",
                        "002",
                        "003",
                        new BigDecimal("500.50"),
                        TransferStatus.SUCCESS,
                        "Test transfer"
                );

        when(reportService.getAccountTransferHistory("002"))
                .thenReturn(List.of(response));

        mockMvc.perform(get(BASE_URL + "/accounts/002/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].transferId").value(10))
                .andExpect(jsonPath("$[0].operationType").value("OUTCOME"))
                .andExpect(jsonPath("$[0].fromAccountNumber").value("002"))
                .andExpect(jsonPath("$[0].toAccountNumber").value("003"))
                .andExpect(jsonPath("$[0].amount").value(500.50))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$[0].comment").value("Test transfer"));

        verify(reportService).getAccountTransferHistory("002");
    }

    @Test
    void shouldReturnEmptyTransferHistory() throws Exception {
        when(reportService.getAccountTransferHistory("002"))
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL + "/accounts/002/history"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(reportService).getAccountTransferHistory("002");
    }

    @Test
    void shouldReturnClientBalanceSummary() throws Exception {
        ClientBalanceSummaryResponse response =
                new ClientBalanceSummaryResponse(
                        "Test Client",
                        2L,
                        new BigDecimal("3000"),
                        new BigDecimal("1500")
                );

        when(reportService.getClientBalanceSummary())
                .thenReturn(List.of(response));

        mockMvc.perform(get(BASE_URL + "/clients/balance-summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Test Client"))
                .andExpect(jsonPath("$[0].accountCount").value(2))
                .andExpect(jsonPath("$[0].totalBalance").value(3000))
                .andExpect(jsonPath("$[0].averageBalance").value(1500));

        verify(reportService).getClientBalanceSummary();
    }

    @Test
    void shouldReturnRichClients() throws Exception {
        BigDecimal minTotalBalance = new BigDecimal("1000");

        RichClientResponse response = new RichClientResponse(
                "Test Client",
                2L,
                new BigDecimal("3000"),
                new BigDecimal("1500")
        );

        when(reportService.getRichClients(minTotalBalance))
                .thenReturn(List.of(response));

        mockMvc.perform(get(BASE_URL + "/clients/rich")
                        .param("minTotalBalance", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Test Client"))
                .andExpect(jsonPath("$[0].accountCount").value(2))
                .andExpect(jsonPath("$[0].totalBalance").value(3000))
                .andExpect(jsonPath("$[0].averageBalance").value(1500));

        verify(reportService).getRichClients(minTotalBalance);
    }

    @Test
    void shouldReturnAccountsWithTransfers() throws Exception {
        when(reportService.getAccountsWithTransfers())
                .thenReturn(List.of(accountResponse));

        mockMvc.perform(get(BASE_URL + "/accounts/with-transfers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].accountNumber").value("002"))
                .andExpect(jsonPath("$[0].balance").value(1500.50));

        verify(reportService).getAccountsWithTransfers();
    }

    @Test
    void shouldReturnNotFoundWhenAccountDoesNotExist() throws Exception {
        when(reportService.getAccountTransferHistory("999"))
                .thenThrow(new AccountNotFoundException("Счёт не найден"));

        mockMvc.perform(get(BASE_URL + "/accounts/999/history"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Счёт не найден"));

        verify(reportService).getAccountTransferHistory("999");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/clients/abc/accounts",
            "/clients/rich?minTotalBalance=-100",
            "/clients/rich?minTotalBalance=abc",
            "/clients/rich"
    })
    void shouldRejectInvalidRequestParameters(String path) throws Exception {
        mockMvc.perform(get(BASE_URL + path))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(reportService);
    }
}