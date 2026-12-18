package german.dev.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Результат выполнения банковского перевода")
public record TransferResultResponse(

        @Schema(description = "Статус выполнения перевода", example = "SUCCESS")
        String status,

        @Schema(description = "Сообщение о результате перевода",
                example = "Transfer completed successfully")
        String message
) {
}