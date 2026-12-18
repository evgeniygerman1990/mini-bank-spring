package german.dev.controller;

import german.dev.controller.error.GlobalExceptionHandler;
import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Client;
import german.dev.domain.Currency;
import german.dev.mapper.AccountMapper;
import german.dev.service.AccountService;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidAccountStatusTransitionException;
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
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AccountControllerTest {

    private static final String BASE_URL = "/api/v1/accounts";

    @Mock
    private AccountService accountService;

    private MockMvc mockMvc;

    private Account account;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new AccountController(accountService, new AccountMapper())
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        Client client = Client.fromDatabaseBuilder()
                .id(1L)
                .fullName("Test Client")
                .phone("123456789")
                .build();

        account = Account.fromDatabaseBuilder()
                .id(2L)
                .accountNumber("002")
                .currency(Currency.RUB)
                .balance(new BigDecimal("1500.50"))
                .status(AccountStatus.ACTIVE)
                .openedAt(Instant.parse("2025-03-12T14:30:00Z"))
                .client(client)
                .build();
    }

    @Test
    void shouldFindAccountById() throws Exception {
        when(accountService.findById(2L)).thenReturn(account);

        mockMvc.perform(get(BASE_URL + "/id/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.clientId").value(1))
                .andExpect(jsonPath("$.clientFullName").value("Test Client"))
                .andExpect(jsonPath("$.accountNumber").value("002"))
                .andExpect(jsonPath("$.currency").value("RUB"))
                .andExpect(jsonPath("$.balance").value(1500.50))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(accountService).findById(2L);
    }

    @Test
    void shouldFindAccountByNumber() throws Exception {
        when(accountService.findByAccountNumber("002"))
                .thenReturn(account);

        mockMvc.perform(get(BASE_URL + "/002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.accountNumber").value("002"));

        verify(accountService).findByAccountNumber("002");
    }

    @Test
    void shouldUpdateAccountStatus() throws Exception {
        mockMvc.perform(patch(BASE_URL + "/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "status": "BLOCKED"
                                }
                                """))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(accountService).updateStatus(2L, AccountStatus.BLOCKED);
    }

    @Test
    void shouldFindActiveAccounts() throws Exception {
        when(accountService.findActiveAccounts())
                .thenReturn(List.of(account));

        mockMvc.perform(get(BASE_URL + "/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].accountNumber").value("002"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));

        verify(accountService).findActiveAccounts();
    }

    @Test
    void shouldFindBlockedAccounts() throws Exception {
        Account blockedAccount = Account.fromDatabaseBuilder()
                .id(3L)
                .accountNumber("003")
                .currency(Currency.RUB)
                .balance(BigDecimal.ZERO)
                .status(AccountStatus.BLOCKED)
                .client(account.getClient())
                .build();

        when(accountService.findBlockedAccounts())
                .thenReturn(List.of(blockedAccount));

        mockMvc.perform(get(BASE_URL + "/blocked"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].accountNumber").value("003"))
                .andExpect(jsonPath("$[0].status").value("BLOCKED"));

        verify(accountService).findBlockedAccounts();
    }

    @Test
    void shouldFindAccountsByClientId() throws Exception {
        when(accountService.findAllByClientId(1L))
                .thenReturn(List.of(account));

        mockMvc.perform(get(BASE_URL + "/client/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].clientId").value(1));

        verify(accountService).findAllByClientId(1L);
    }

    @Test
    void shouldFindAccountsByCurrency() throws Exception {
        when(accountService.findAccountsByCurrency(Currency.RUB))
                .thenReturn(List.of(account));

        mockMvc.perform(get(BASE_URL)
                        .param("currency", "RUB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].currency").value("RUB"));

        verify(accountService).findAccountsByCurrency(Currency.RUB);
    }

    @Test
    void shouldFindAccountsWithBalanceGreaterThan() throws Exception {
        BigDecimal minBalance = new BigDecimal("1000");

        when(accountService.findAccountsWithBalanceGreaterThan(minBalance))
                .thenReturn(List.of(account));

        mockMvc.perform(get(BASE_URL + "/search")
                        .param("minBalance", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].balance").value(1500.50));

        verify(accountService)
                .findAccountsWithBalanceGreaterThan(minBalance);
    }

    @Test
    void shouldReturnEmptyListWhenNoActiveAccounts() throws Exception {
        when(accountService.findActiveAccounts())
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL + "/active"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(accountService).findActiveAccounts();
    }

    @Test
    void shouldReturnNotFoundWhenAccountIdDoesNotExist() throws Exception {
        when(accountService.findById(999L))
                .thenThrow(new AccountNotFoundException("Счёт не найден"));

        mockMvc.perform(get(BASE_URL + "/id/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Счёт не найден"));

        verify(accountService).findById(999L);
    }

    @Test
    void shouldReturnNotFoundWhenAccountNumberDoesNotExist() throws Exception {
        when(accountService.findByAccountNumber("999"))
                .thenThrow(new AccountNotFoundException("Счёт не найден"));

        mockMvc.perform(get(BASE_URL + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Счёт не найден"));

        verify(accountService).findByAccountNumber("999");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"status\": null}",
            "{\"status\": \"UNKNOWN\"}",
            "{"
    })
    void shouldRejectInvalidStatusRequest(String requestBody) throws Exception {
        mockMvc.perform(patch(BASE_URL + "/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(accountService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/id/abc",
            "/client/abc",
            "?currency=UNKNOWN",
            "",
            "/search?minBalance=-100",
            "/search?minBalance=abc",
            "/search"
    })
    void shouldRejectInvalidRequestParameters(String path) throws Exception {
        mockMvc.perform(get(BASE_URL + path))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingMissingAccount() throws Exception {
        doThrow(new AccountNotFoundException("Счёт не найден"))
                .when(accountService)
                .updateStatus(999L, AccountStatus.BLOCKED);

        mockMvc.perform(patch(BASE_URL + "/999/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "status": "BLOCKED"
                            }
                            """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        verify(accountService).updateStatus(999L, AccountStatus.BLOCKED);
    }

    @Test
    void shouldReturnConflictWhenStatusTransitionIsInvalid() throws Exception {
        doThrow(new InvalidAccountStatusTransitionException(
                "Недопустимый переход статуса"
        ))
                .when(accountService)
                .updateStatus(2L, AccountStatus.ACTIVE);

        mockMvc.perform(patch(BASE_URL + "/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "status": "ACTIVE"
                            }
                            """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Недопустимый переход статуса"));

        verify(accountService).updateStatus(2L, AccountStatus.ACTIVE);
    }
}
