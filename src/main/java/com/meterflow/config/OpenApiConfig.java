package com.meterflow.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI specification metadata for MeterFlow.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI meterFlowOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MeterFlow API")
                        .description("Usage-based SaaS billing system")
                        .version("0.0.1-SNAPSHOT"));
    }
}
