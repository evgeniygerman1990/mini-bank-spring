package german.dev.controller;

import german.dev.controller.error.GlobalExceptionHandler;
import german.dev.domain.TransferStatus;
import german.dev.dto.TransferResponse;
import german.dev.service.TransferQueryService;
import german.dev.service.TransferService;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidTransferException;
import german.dev.exception.NotEnoughMoneyException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TransferControllerTest {

    private static final String BASE_URL = "/api/v1/transfers";

    @Mock
    private TransferService transferService;

    @Mock
    private TransferQueryService transferQueryService;

    private MockMvc mockMvc;

    private TransferResponse transferResponse;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new TransferController(
                                transferService,
                                transferQueryService
                        )
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        transferResponse = new TransferResponse(
                10L,
                "001",
                "002",
                new BigDecimal("500.50"),
                TransferStatus.SUCCESS,
                "Test transfer",
                LocalDateTime.of(2026, 1, 15, 10, 30)
        );
    }

    @Test
    void shouldCreateTransfer() throws Exception {
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fromAccountNumber": "001",
                                    "toAccountNumber": "002",
                                    "amount": 500.50,
                                    "comment": "Test transfer"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message")
                        .value("Transfer completed successfully"));

        verify(transferService).transfer(
                "001",
                "002",
                new BigDecimal("500.50"),
                "Test transfer"
        );
    }

    @Test
    void shouldCreateTransferWithoutComment() throws Exception {
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fromAccountNumber": "001",
                                    "toAccountNumber": "002",
                                    "amount": 500
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        verify(transferService).transfer(
                "001",
                "002",
                new BigDecimal("500"),
                null
        );
    }

    @Test
    void shouldFindTransfersByAccountId() throws Exception {
        when(transferQueryService.findByAccountId(1L))
                .thenReturn(List.of(transferResponse));

        mockMvc.perform(get(BASE_URL + "/account/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].fromAccountNumber").value("001"))
                .andExpect(jsonPath("$[0].toAccountNumber").value("002"))
                .andExpect(jsonPath("$[0].amount").value(500.50))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$[0].comment").value("Test transfer"));

        verify(transferQueryService).findByAccountId(1L);
    }

    @Test
    void shouldFindOutgoingTransfers() throws Exception {
        when(transferQueryService.findOutgoingTransfers(1L))
                .thenReturn(List.of(transferResponse));

        mockMvc.perform(get(BASE_URL + "/account/1/outgoing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fromAccountNumber").value("001"));

        verify(transferQueryService).findOutgoingTransfers(1L);
    }

    @Test
    void shouldFindIncomingTransfers() throws Exception {
        when(transferQueryService.findIncomingTransfers(2L))
                .thenReturn(List.of(transferResponse));

        mockMvc.perform(get(BASE_URL + "/account/2/incoming"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].toAccountNumber").value("002"));

        verify(transferQueryService).findIncomingTransfers(2L);
    }

    @Test
    void shouldFindSuccessfulTransfers() throws Exception {
        when(transferQueryService.findSuccessfulTransfers())
                .thenReturn(List.of(transferResponse));

        mockMvc.perform(get(BASE_URL + "/successful"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"));

        verify(transferQueryService).findSuccessfulTransfers();
    }

    @Test
    void shouldFindTransfersWithoutComment() throws Exception {
        TransferResponse responseWithoutComment = new TransferResponse(
                11L,
                "001",
                "002",
                new BigDecimal("500"),
                TransferStatus.SUCCESS,
                null,
                LocalDateTime.of(2026, 1, 15, 11, 30)
        );

        when(transferQueryService.findTransfersWithoutComment())
                .thenReturn(List.of(responseWithoutComment));

        mockMvc.perform(get(BASE_URL + "/without-comment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(11))
                .andExpect(jsonPath("$[0].comment").doesNotExist());

        verify(transferQueryService).findTransfersWithoutComment();
    }

    @Test
    void shouldFindLargeTransfers() throws Exception {
        BigDecimal minAmount = new BigDecimal("400");

        when(transferQueryService.findLargeTransfers(minAmount))
                .thenReturn(List.of(transferResponse));

        mockMvc.perform(get(BASE_URL + "/large")
                        .param("minAmount", "400"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].amount").value(500.50));

        verify(transferQueryService).findLargeTransfers(minAmount);
    }

    @Test
    void shouldReturnEmptyTransferList() throws Exception {
        when(transferQueryService.findByAccountId(1L))
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL + "/account/1"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(transferQueryService).findByAccountId(1L);
    }

    private static final String VALID_REQUEST = """
        {
            "fromAccountNumber": "001",
            "toAccountNumber": "002",
            "amount": 500,
            "comment": "Test transfer"
        }
        """;

    @ParameterizedTest
    @ValueSource(strings = {"null", "0", "-100"})
    void shouldRejectInvalidAmount(String amount) throws Exception {
        String requestBody = """
            {
                "fromAccountNumber": "001",
                "toAccountNumber": "002",
                "amount": %s
            }
            """.formatted(amount);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[0].field").value("amount"));

        verifyNoInteractions(transferService, transferQueryService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "null",
            "\"\"",
            "\"   \""
    })
    void shouldRejectInvalidSenderAccount(String accountNumber) throws Exception {
        String requestBody = """
            {
                "fromAccountNumber": %s,
                "toAccountNumber": "002",
                "amount": 500
            }
            """.formatted(accountNumber);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field")
                        .value("fromAccountNumber"));

        verifyNoInteractions(transferService, transferQueryService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "null",
            "\"\"",
            "\"   \""
    })
    void shouldRejectInvalidReceiverAccount(String accountNumber) throws Exception {
        String requestBody = """
            {
                "fromAccountNumber": "001",
                "toAccountNumber": %s,
                "amount": 500
            }
            """.formatted(accountNumber);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field")
                        .value("toAccountNumber"));

        verifyNoInteractions(transferService, transferQueryService);
    }

    @Test
    void shouldRejectMalformedJson() throws Exception {
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(transferService, transferQueryService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/account/abc",
            "/account/abc/outgoing",
            "/account/abc/incoming",
            "/large?minAmount=-100",
            "/large?minAmount=abc",
            "/large"
    })
    void shouldRejectInvalidQueryParameters(String path) throws Exception {
        mockMvc.perform(get(BASE_URL + path))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(transferService, transferQueryService);
    }

    @Test
    void shouldReturnBadRequestWhenTransferIsInvalid() throws Exception {
        doThrow(new InvalidTransferException(
                "Сумма перевода превышает установленный лимит"
        ))
                .when(transferService)
                .transfer("001", "002", new BigDecimal("500"), "Test transfer");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Сумма перевода превышает установленный лимит"));

        verify(transferService)
                .transfer("001", "002", new BigDecimal("500"), "Test transfer");
    }

    @Test
    void shouldReturnNotFoundWhenAccountDoesNotExist() throws Exception {
        doThrow(new AccountNotFoundException("Счёт не найден"))
                .when(transferService)
                .transfer("001", "002", new BigDecimal("500"), "Test transfer");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Счёт не найден"));
    }

    @Test
    void shouldReturnConflictWhenBalanceIsInsufficient() throws Exception {
        doThrow(new NotEnoughMoneyException("Недостаточно средств на счёте"))
                .when(transferService)
                .transfer("001", "002", new BigDecimal("500"), "Test transfer");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Недостаточно средств на счёте"));
    }
}