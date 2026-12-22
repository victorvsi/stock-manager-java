package com.victorvsi.stockmanager.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import java.util.stream.Stream;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI stockManagerOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Stock Manager API")
                        .description("Inventory management REST API.")
                        .version("v1")
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")))
                .tags(Stream.of("Categories", "Products", "Suppliers", "Stock movements", "Reports", "Health")
                        .map(name -> new Tag().name(name))
                        .toList());
    }

    @Bean
    OperationCustomizer errorResponses() {
        return (operation, handler) -> {
            List<Parameter> parameters = operation.getParameters() == null ? List.of() : operation.getParameters();
            if (!parameters.isEmpty() || operation.getRequestBody() != null) {
                addError(operation, HttpStatus.BAD_REQUEST);
            }
            if (parameters.stream().anyMatch(parameter -> "path".equals(parameter.getIn()))) {
                addError(operation, HttpStatus.NOT_FOUND);
            }
            if (!handler.hasMethodAnnotation(GetMapping.class)) {
                addError(operation, HttpStatus.CONFLICT);
            }
            return operation;
        };
    }

    private static void addError(Operation operation, HttpStatus status) {
        operation
                .getResponses()
                .addApiResponse(
                        String.valueOf(status.value()), new ApiResponse().description(status.getReasonPhrase()));
    }
}
