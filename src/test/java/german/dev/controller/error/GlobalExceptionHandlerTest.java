package german.dev.controller.error;

import german.dev.dto.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private static final String REQUEST_PATH = "/api/v1/accounts/002";

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    private final MockHttpServletRequest request =
            new MockHttpServletRequest("GET", REQUEST_PATH);

    @Test
    void shouldHandleIllegalArgument() {
        ResponseEntity<ErrorResponse> response =
                handler.handleIllegalArgument(request);

        assertErrorResponse(
                response,
                400,
                "Bad Request",
                "Некорректные аргументы запроса"
        );
    }

    @Test
    void shouldHandleUnexpectedException() {
        RuntimeException exception =
                new RuntimeException("Внутренние технические сведения");

        ResponseEntity<ErrorResponse> response =
                handler.handleUnexpectedError(exception, request);

        assertErrorResponse(
                response,
                500,
                "Internal Server Error",
                "Внутренняя ошибка сервера"
        );
    }

    @Test
    void shouldPreserveSpringClientErrorAndHeaders() {
        HttpRequestMethodNotSupportedException exception =
                new HttpRequestMethodNotSupportedException(
                        "POST",
                        List.of("GET")
                );

        ResponseEntity<ErrorResponse> response =
                handler.handleUnexpectedError(exception, request);

        assertErrorResponse(
                response,
                405,
                "Method Not Allowed",
                "Method Not Allowed"
        );

        assertEquals(
                Set.of(HttpMethod.GET),
                response.getHeaders().getAllow()
        );
    }

    @Test
    void shouldHandleSpringServerError() {
        ResponseStatusException exception =
                new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Технические сведения о сервере"
                );

        ResponseEntity<ErrorResponse> response =
                handler.handleUnexpectedError(exception, request);

        assertErrorResponse(
                response,
                503,
                "Service Unavailable",
                "Внутренняя ошибка сервера"
        );
    }

    @Test
    void shouldHandleUnknownHttpStatus() {
        ResponseStatusException exception =
                new ResponseStatusException(
                        HttpStatusCode.valueOf(499),
                        "Нестандартная ошибка"
                );

        ResponseEntity<ErrorResponse> response =
                handler.handleUnexpectedError(exception, request);

        assertErrorResponse(
                response,
                499,
                "HTTP 499",
                "HTTP 499"
        );
    }

    @Test
    void shouldHandleReturnValueValidationError() {
        HandlerMethodValidationException exception =
                mock(HandlerMethodValidationException.class);

        when(exception.isForReturnValue()).thenReturn(true);
        when(exception.getStatusCode())
                .thenReturn(HttpStatus.INTERNAL_SERVER_ERROR);
        when(exception.getHeaders()).thenReturn(HttpHeaders.EMPTY);

        ResponseEntity<ErrorResponse> response =
                handler.handleMethodValidation(exception, request);

        assertErrorResponse(
                response,
                500,
                "Internal Server Error",
                "Внутренняя ошибка сервера"
        );
    }

    private void assertErrorResponse(
            ResponseEntity<ErrorResponse> response,
            int expectedStatus,
            String expectedError,
            String expectedMessage
    ) {
        assertEquals(expectedStatus, response.getStatusCode().value());

        ErrorResponse body = response.getBody();

        assertNotNull(body);
        assertEquals(expectedStatus, body.status());
        assertEquals(expectedError, body.error());
        assertEquals(expectedMessage, body.message());
        assertEquals(REQUEST_PATH, body.path());
        assertNotNull(body.timestamp());
        assertTrue(body.errors().isEmpty());
    }
}