package german.dev.config;

import german.dev.dto.ErrorResponse;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springdoc.core.customizers.OpenApiCustomizer;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Mini Bank API",
                version = "1.0",
                description = "REST API банковского приложения"
        )
)
public class OpenApiConfiguration {

        @Bean
        public OpenAPI openAPI() {
                Components components = new Components();

                ResolvedSchema errorSchema = ModelConverters.getInstance()
                        .resolveAsResolvedSchema(
                                new AnnotatedType(ErrorResponse.class)
                                        .resolveAsRef(true)
                        );

                errorSchema.referencedSchemas.forEach(components::addSchemas);

                components
                        .addResponses("BadRequest",
                                errorResponse("Некорректные данные запроса", errorSchema.schema))
                        .addResponses("NotFound",
                                errorResponse("Запрашиваемый ресурс не найден", errorSchema.schema))
                        .addResponses("Conflict",
                                errorResponse("Конфликт с текущим состоянием ресурса", errorSchema.schema))
                        .addResponses("InternalServerError",
                                errorResponse("Внутренняя ошибка сервера", errorSchema.schema));

                return new OpenAPI().components(components);
        }

        private ApiResponse errorResponse(String description, Schema<?> schema) {
                return new ApiResponse()
                        .description(description)
                        .content(new Content()
                                .addMediaType(
                                        org.springframework.http.MediaType.APPLICATION_JSON_VALUE,
                                        new MediaType().schema(schema)
                                ));
        }

        @Bean
        public OpenApiCustomizer commonErrorResponseCustomizer() {
                return openApi -> openApi.getPaths().forEach((path, pathItem) -> {
                        if (path.startsWith("/api/v1/")) {
                                pathItem.readOperations().forEach(operation ->
                                        operation.getResponses().putIfAbsent(
                                                "500",
                                                new ApiResponse()
                                                        .$ref("#/components/responses/InternalServerError")
                                        )
                                );
                        }
                });
        }
}