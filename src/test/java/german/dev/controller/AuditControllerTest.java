package german.dev.controller;

import german.dev.audit.AuditEvent;
import german.dev.audit.AuditEventType;
import german.dev.audit.AuditService;
import german.dev.controller.error.GlobalExceptionHandler;
import german.dev.mapper.AuditEventMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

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
class AuditControllerTest {

    private static final String BASE_URL = "/api/v1/audit-events";

    @Mock
    private AuditService auditService;

    private MockMvc mockMvc;

    private AuditEvent successEvent;
    private AuditEvent failedEvent;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new AuditController(
                                auditService,
                                new AuditEventMapper()
                        )
                )
                .setCustomArgumentResolvers(
                        new PageableHandlerMethodArgumentResolver()
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        successEvent = AuditEvent.fromDatabaseBuilder()
                .id(1L)
                .eventType(AuditEventType.TRANSFER_SUCCESS)
                .entityType("TRANSFER")
                .entityId(10L)
                .accountNumber("002")
                .message("Перевод выполнен успешно")
                .success(true)
                .createdAt(LocalDateTime.of(2026, 1, 15, 10, 30))
                .build();

        failedEvent = AuditEvent.fromDatabaseBuilder()
                .id(2L)
                .eventType(AuditEventType.TRANSFER_FAILED)
                .entityType("TRANSFER")
                .accountNumber("002")
                .message("Недостаточно средств")
                .success(false)
                .createdAt(LocalDateTime.of(2026, 1, 15, 11, 30))
                .build();
    }

    @Test
    void shouldReturnAuditEventsWithDefaultPagination() throws Exception {
        PageRequest pageable = PageRequest.of(0, 20);

        when(auditService.findAll(pageable))
                .thenReturn(new PageImpl<>(
                        List.of(successEvent, failedEvent),
                        pageable,
                        2
                ));

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].eventType")
                        .value("TRANSFER_SUCCESS"))
                .andExpect(jsonPath("$.content[0].success").value(true))
                .andExpect(jsonPath("$.content[1].eventType")
                        .value("TRANSFER_FAILED"))
                .andExpect(jsonPath("$.content[1].success").value(false))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.totalPages").value(1));

        verify(auditService).findAll(pageable);
    }

    @Test
    void shouldReturnAuditEventsWithCustomPagination() throws Exception {
        PageRequest pageable = PageRequest.of(2, 2);

        when(auditService.findAll(pageable))
                .thenReturn(new PageImpl<>(
                        List.of(successEvent),
                        pageable,
                        5
                ));

        mockMvc.perform(get(BASE_URL)
                        .param("page", "2")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page.number").value(2))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(5))
                .andExpect(jsonPath("$.page.totalPages").value(3));

        verify(auditService).findAll(pageable);
    }

    @Test
    void shouldFilterAuditEventsByEventType() throws Exception {
        PageRequest pageable = PageRequest.of(0, 20);

        when(auditService.findByEventType(
                AuditEventType.TRANSFER_FAILED, pageable
        )).thenReturn(new PageImpl<>(
                List.of(failedEvent), pageable, 1
        ));

        mockMvc.perform(get(BASE_URL)
                        .param("eventType", "TRANSFER_FAILED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].eventType")
                        .value("TRANSFER_FAILED"))
                .andExpect(jsonPath("$.content[0].success").value(false))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        verify(auditService).findByEventType(
                AuditEventType.TRANSFER_FAILED, pageable
        );
    }

    @Test
    void shouldReturnEmptyPage() throws Exception {
        PageRequest pageable = PageRequest.of(0, 20);

        when(auditService.findAll(pageable))
                .thenReturn(Page.empty(pageable));

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(0))
                .andExpect(jsonPath("$.page.totalPages").value(0));

        verify(auditService).findAll(pageable);
    }

    @Test
    void shouldFindAuditEventsByAccountNumber() throws Exception {
        when(auditService.findByAccountNumber("002"))
                .thenReturn(List.of(successEvent, failedEvent));

        mockMvc.perform(get(BASE_URL + "/account/002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].accountNumber").value("002"))
                .andExpect(jsonPath("$[0].entityType").value("TRANSFER"))
                .andExpect(jsonPath("$[0].entityId").value(10))
                .andExpect(jsonPath("$[1].accountNumber").value("002"));

        verify(auditService).findByAccountNumber("002");
    }

    @Test
    void shouldFindFailedAuditEvents() throws Exception {
        when(auditService.findFailedEvents())
                .thenReturn(List.of(failedEvent));

        mockMvc.perform(get(BASE_URL + "/failed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].eventType")
                        .value("TRANSFER_FAILED"))
                .andExpect(jsonPath("$[0].success").value(false))
                .andExpect(jsonPath("$[0].message")
                        .value("Недостаточно средств"));

        verify(auditService).findFailedEvents();
    }

    @Test
    void shouldReturnEmptyListWhenNoFailedEvents() throws Exception {
        when(auditService.findFailedEvents())
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL + "/failed"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(auditService).findFailedEvents();
    }

    @Test
    void shouldRejectInvalidEventType() throws Exception {
        mockMvc.perform(get(BASE_URL)
                        .param("eventType", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(auditService);
    }
}