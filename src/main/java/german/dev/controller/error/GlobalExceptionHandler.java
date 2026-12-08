package german.dev.controller.error;

import german.dev.dto.ErrorResponse;
import german.dev.dto.ErrorResponse.FieldValidationError;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidAccountStatusTransitionException;
import german.dev.exception.InvalidTransferException;
import german.dev.exception.NotEnoughMoneyException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String INTERNAL_ERROR_MESSAGE = "Внутренняя ошибка сервера";

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(
            HandlerMethodValidationException exception, HttpServletRequest request
    ) {
        if (exception.isForReturnValue()) {
            return handleUnexpectedError(exception, request);
        }

        return errorResponse(
                HttpStatus.BAD_REQUEST, "Проверьте параметры запроса", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException exception, HttpServletRequest request
    ) {
        var errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldValidationError(error.getField(), error.getDefaultMessage()))
                .toList();

        return errorResponse(HttpStatus.BAD_REQUEST, "Проверьте поля запроса", request, errors);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleArgumentTypeMismatch(
            MethodArgumentTypeMismatchException exception, HttpServletRequest request
    ) {
        return errorResponse(HttpStatus.BAD_REQUEST,
                "Некорректное значение параметра «%s»".formatted(exception.getName()), request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingRequestParameter(
            MissingServletRequestParameterException exception, HttpServletRequest request
    ) {
        return errorResponse(HttpStatus.BAD_REQUEST,
                "Отсутствует обязательный параметр «%s»".formatted(exception.getParameterName()), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableRequest(HttpServletRequest request) {
        return errorResponse(HttpStatus.BAD_REQUEST, "Некорректное тело запроса", request);
    }

    private ResponseEntity<ErrorResponse> errorResponse(
            HttpStatus status, String message, HttpServletRequest request
    ) {
        return errorResponse(status, message, request, List.of());
    }

    private ResponseEntity<ErrorResponse> errorResponse(
            HttpStatusCode status, String message, HttpServletRequest request, List<FieldValidationError> errors
    ) {
        return errorResponse(status, message, request, errors, HttpHeaders.EMPTY);
    }

    private ResponseEntity<ErrorResponse> errorResponse(
            HttpStatusCode status, String message, HttpServletRequest request,
            List<FieldValidationError> errors, HttpHeaders headers
    ) {
        var body = new ErrorResponse(
                LocalDateTime.now(ZoneOffset.UTC),
                status.value(),
                statusReason(status),
                message,
                request.getRequestURI(),
                errors
        );
        return ResponseEntity.status(status).headers(headers).body(body);
    }

    private static String statusReason(HttpStatusCode status) {
        HttpStatus knownStatus = HttpStatus.resolve(status.value());
        return knownStatus == null ? "HTTP " + status.value() : knownStatus.getReasonPhrase();
    }

    @ExceptionHandler(InvalidTransferException.class)
    public ResponseEntity<ErrorResponse> handleInvalidTransfer(
            InvalidTransferException exception, HttpServletRequest request) {
        return errorResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(AccountNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAccountNotFound(
            AccountNotFoundException exception, HttpServletRequest request
    ) {
        return errorResponse(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(NotEnoughMoneyException.class)
    public ResponseEntity<ErrorResponse> handleNotEnoughMoney(
            NotEnoughMoneyException exception, HttpServletRequest request) {
        return errorResponse(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidAccountStatusTransitionException.class)
    public ResponseEntity<ErrorResponse> handleInvalidAccountStatusTransition(
            InvalidAccountStatusTransitionException exception, HttpServletRequest request) {
        return errorResponse(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(HttpServletRequest request) {
        return errorResponse(HttpStatus.BAD_REQUEST, "Некорректные аргументы запроса", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedError(Exception exception, HttpServletRequest request) {
        if (exception instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            String message = statusReason(status);
            if (status.is5xxServerError()) {
                log.error("Серверная ошибка при обработке запроса", exception);
                message = INTERNAL_ERROR_MESSAGE;
            }
            return errorResponse(status, message, request, List.of(), springError.getHeaders());
        }

        log.error("Необработанная ошибка при обработке запроса", exception);
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR_MESSAGE, request);
    }
}
