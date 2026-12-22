package com.victorvsi.stockmanager.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI stockManagerOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Stock Manager API")
                        .description("Inventory management REST API.")
                        .version("v1")
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")));
    }
}
