package az.iktex.organization.structure.testders.config;

import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.response.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI schoolOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("School API")
                        .version("1.0.0")
                        .description("Tələbə, kurs, şöbə, işçi, müəllif, kitab və istifadəçi API-si\n\n"
                                + errorCodeTable()));
    }

    @Bean
    public OpenApiCustomizer globalOpenApiCustomizer() {
        return openApi -> {
            // ErrorResponse sxemini əl ilə əlavə edirik
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            ModelConverters.getInstance()
                    .read(ErrorResponse.class)
                    .forEach(openApi.getComponents()::addSchemas);

            openApi.getPaths().values().forEach(pathItem ->
                    pathItem.readOperations().forEach(operation -> {
                        operation.addParametersItem(acceptLanguageHeader());
                        operation.addParametersItem(traceIdHeader());

                        operation.getResponses()
                                .addApiResponse("400", errorResponse("Yanlış sorğu"))
                                .addApiResponse("404", errorResponse("Tapılmadı"))
                                .addApiResponse("409", errorResponse("Konflikt"))
                                .addApiResponse("500", errorResponse("Daxili server xətası"));
                    }));
        };
    }

    private Parameter acceptLanguageHeader() {
        StringSchema schema = new StringSchema();
        schema.setEnum(List.of("az", "eng", "rus"));

        return new Parameter()
                .in("header")
                .name("Accept-Language")
                .description("Xəta mesajlarının dili")
                .required(false)
                .schema(schema);
    }

    private Parameter traceIdHeader() {
        return new Parameter()
                .in("header")
                .name("X-Trace-Id")
                .description("8-64 simvol: hərf, rəqəm, tire. Boşdursa avtomatik yaradılır")
                .required(false)
                .schema(new StringSchema());
    }

    private ApiResponse errorResponse(String description) {
        Schema<?> schema = new Schema<>().$ref("#/components/schemas/ErrorResponse");

        return new ApiResponse()
                .description(description)
                .content(new Content()
                        .addMediaType("application/json", new MediaType().schema(schema)));
    }

    // Bonus: xəta kodları cədvəli enum-dan avtomatik qurulur
    private String errorCodeTable() {
        StringBuilder table = new StringBuilder("""
                ### Xəta kodları

                | Kod | HTTP | Ad | Bundle açarı |
                |---|---|---|---|
                """);

        for (ErrorCode error : ErrorCode.values()) {
            table.append("| %s | %d | %s | %s |%n".formatted(
                    error.getCode(),
                    error.getStatus().value(),
                    error.name(),
                    error.getMessageKey()));
        }
        return table.toString();
    }
}