package german.dev.controller;

import german.dev.audit.AuditEventType;
import german.dev.audit.AuditService;
import german.dev.dto.AuditEventResponse;
import german.dev.mapper.AuditEventMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
@RequiredArgsConstructor
@RequestMapping("/api/v1/audit-events")
@Tag(name = "Аудит", description = "Просмотр событий аудита банковских операций")
public class AuditController {

    private final AuditService auditService;
    private final AuditEventMapper auditEventMapper;

    @GetMapping
    @Operation(
            summary = "Получение событий аудита с пагинацией",
            parameters = {
                    @Parameter(
                            name = "page",
                            description = "Номер страницы, начиная с нуля",
                            in = ParameterIn.QUERY,
                            schema = @Schema(type = "integer", defaultValue = "0")
                    ),
                    @Parameter(
                            name = "size",
                            description = "Количество элементов на странице",
                            in = ParameterIn.QUERY,
                            schema = @Schema(type = "integer", defaultValue = "20")
                    )
            }
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Страница событий аудита успешно получена",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            )
    })
    public PagedModel<AuditEventResponse> findAll(
            @Parameter(hidden = true)
            @PageableDefault(size = 20) Pageable pageable,

            @Parameter(description = "Тип события аудита")
            @RequestParam(name = "eventType", required = false) AuditEventType eventType
    ) {
        log.debug("Запрос страницы событий аудита");

        var pageRequest = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        var page = eventType == null
                ? auditService.findAll(pageRequest)
                : auditService.findByEventType(eventType, pageRequest);

        return new PagedModel<>(page.map(auditEventMapper::toResponse));
    }

    @GetMapping("/account/{accountNumber}")
    @Operation(summary = "Получение событий аудита по номеру счёта")
    public List<AuditEventResponse> findByAccountNumber(
            @Parameter(description = "Номер банковского счёта", example = "002")
            @PathVariable("accountNumber") String accountNumber) {
        log.debug("Запрос аудита по номеру счёта");
        return auditService.findByAccountNumber(accountNumber).stream()
                .map(auditEventMapper::toResponse)
                .toList();
    }

    @GetMapping("/failed")
    @Operation(summary = "Получение неуспешных событий аудита")
    public List<AuditEventResponse> findFailedEvents() {
        log.debug("Запрос событий аудита с ошибками");
        return auditService.findFailedEvents().stream()
                .map(auditEventMapper::toResponse)
                .toList();
    }
}
