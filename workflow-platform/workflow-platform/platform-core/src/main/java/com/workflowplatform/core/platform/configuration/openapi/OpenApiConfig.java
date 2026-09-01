package com.workflowplatform.core.platform.configuration.openapi;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI workflowPlatformOpenApi() {
        return new OpenAPI().info(new Info().title("Workflow Platform API").version("v1"));
    }
}
