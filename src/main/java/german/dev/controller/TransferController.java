package german.dev.controller;

import german.dev.dto.TransferRequest;
import german.dev.dto.TransferResponse;
import german.dev.dto.TransferResultResponse;
import german.dev.service.TransferQueryService;
import german.dev.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/transfers")
@Tag(name = "Переводы", description = "Выполнение и просмотр банковских переводов")
public class TransferController {

    private final TransferService transferService;

    private final TransferQueryService transferQueryService;

    @PostMapping
    @Operation(
            summary = "Выполнение перевода между счетами",
            description = "Выполняет перевод с проверкой баланса, статусов счетов и установленных ограничений"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Перевод успешно выполнен",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            ),
            @ApiResponse(
                    responseCode = "404",
                    ref = "#/components/responses/NotFound"
            ),
            @ApiResponse(
                    responseCode = "409",
                    ref = "#/components/responses/Conflict"
            )
    })
    public TransferResultResponse createTransfer(
            @Valid @RequestBody TransferRequest request
    ) {
        log.debug("Запрос на перевод");
        transferService.transfer(
                request.fromAccountNumber(),
                request.toAccountNumber(),
                request.amount(),
                request.comment()
        );
        return new TransferResultResponse("SUCCESS", "Transfer completed successfully");
    }

    @GetMapping("/account/{accountId}")
    @Operation(summary = "Получение всех переводов по счёту")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Список переводов успешно получен",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            )
    })
    public List<TransferResponse> findByAccountId(
            @Parameter(description = "Идентификатор банковского счёта", example = "2")
            @PathVariable("accountId") Long accountId
    ) {
        log.debug("Запрос переводов по счёту");
        return transferQueryService.findByAccountId(accountId);
    }

    @GetMapping("/account/{accountId}/outgoing")
    @Operation(summary = "Получение исходящих переводов")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Список переводов успешно получен",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            )
    })
    public List<TransferResponse> findOutgoingTransfers(
            @Parameter(description = "Идентификатор банковского счёта", example = "2")
            @PathVariable("accountId") Long accountId
    ) {
        log.debug("Запрос исходящих переводов");
        return transferQueryService.findOutgoingTransfers(accountId);
    }

    @GetMapping("/account/{accountId}/incoming")
    @Operation(summary = "Получение входящих переводов")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Список переводов успешно получен",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            )
    })
    public List<TransferResponse> findIncomingTransfers(
            @Parameter(description = "Идентификатор банковского счёта", example = "2")
            @PathVariable("accountId") Long accountId
    ) {
        log.debug("Запрос входящих переводов");
        return transferQueryService.findIncomingTransfers(accountId);
    }

    @GetMapping("/successful")
    @Operation(summary = "Получение успешных переводов")
    public List<TransferResponse> findSuccessfulTransfers() {
        log.debug("Запрос успешных переводов");
        return transferQueryService.findSuccessfulTransfers();
    }

    @GetMapping("/without-comment")
    @Operation(summary = "Получение переводов без комментариев")
    public List<TransferResponse> findTransfersWithoutComment() {
        log.debug("Запрос переводов без комментария");
        return transferQueryService.findTransfersWithoutComment();
    }

    @GetMapping("/large")
    @Operation(summary = "Поиск переводов с суммой выше заданной")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Список переводов успешно получен",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    ref = "#/components/responses/BadRequest"
            )
    })
    public List<TransferResponse> findLargeTransfers(
            @Parameter(description = "Минимальная сумма перевода", example = "100000")
            @RequestParam("minAmount") @PositiveOrZero BigDecimal minAmount
    ) {
        log.debug("Запрос переводов по минимальной сумме");
        return transferQueryService.findLargeTransfers(minAmount);
    }
}
