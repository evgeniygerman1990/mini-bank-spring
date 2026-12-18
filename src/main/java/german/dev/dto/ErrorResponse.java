package german.dev.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Ответ об ошибке при обработке запроса")
public record ErrorResponse(

        @Schema(description = "Дата и время ошибки в UTC",
                example = "2026-12-18T10:30:00")
        LocalDateTime timestamp,

        @Schema(description = "HTTP-код ошибки", example = "400")
        int status,

        @Schema(description = "Название HTTP-ошибки", example = "Bad Request")
        String error,

        @Schema(description = "Описание причины ошибки",
                example = "Проверьте поля запроса")
        String message,

        @Schema(description = "Путь запроса", example = "/api/v1/transfers")
        String path,

        @Schema(description = "Ошибки валидации отдельных полей. Отсутствуют при пустом списке")
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        List<FieldValidationError> errors
) {

    @Schema(description = "Ошибка валидации поля запроса")
    public record FieldValidationError(

            @Schema(description = "Название поля", example = "amount")
            String field,

            @Schema(description = "Описание ошибки валидации",
                    example = "Сумма перевода должна быть положительной")
            String message
    ) {
    }
}