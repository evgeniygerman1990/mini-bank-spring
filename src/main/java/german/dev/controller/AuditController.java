package german.dev.controller;

import german.dev.audit.AuditEventType;
import german.dev.audit.AuditService;
import german.dev.dto.AuditEventResponse;
import german.dev.mapper.AuditEventMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/audit-events")
public class AuditController {

    private final AuditService auditService;
    private final AuditEventMapper auditEventMapper;

    public AuditController(AuditService auditService, AuditEventMapper auditEventMapper) {
        this.auditService = auditService;
        this.auditEventMapper = auditEventMapper;
    }

    @GetMapping
    public PagedModel<AuditEventResponse> findAll(
            @PageableDefault(size = 20) Pageable pageable,
            @RequestParam(name = "eventType", required = false) AuditEventType eventType
    ) {
        log.debug("Запрос страницы событий аудита");
        var pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        var page = eventType == null
                ? auditService.findAll(pageRequest)
                : auditService.findByEventType(eventType, pageRequest);
        return new PagedModel<>(page.map(auditEventMapper::toResponse));
    }

    @GetMapping("/account/{accountNumber}")
    public List<AuditEventResponse> findByAccountNumber(@PathVariable("accountNumber") String accountNumber) {
        log.debug("Запрос аудита по номеру счёта");
        return auditService.findByAccountNumber(accountNumber).stream()
                .map(auditEventMapper::toResponse)
                .toList();
    }

    @GetMapping("/failed")
    public List<AuditEventResponse> findFailedEvents() {
        log.debug("Запрос событий аудита с ошибками");
        return auditService.findFailedEvents().stream()
                .map(auditEventMapper::toResponse)
                .toList();
    }

}
