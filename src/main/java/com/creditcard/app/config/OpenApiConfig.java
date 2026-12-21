package com.creditcard.app.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI creditCardOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Credit Card Service API")
                        .description("Learning project: customers, cards, and transactions for a credit card backend")
                        .version("v1.0"));
    }
}
