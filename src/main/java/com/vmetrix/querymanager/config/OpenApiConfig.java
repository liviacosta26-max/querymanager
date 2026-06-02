package com.vmetrix.querymanager.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI queryManagerOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("VMetrix Query Manager API")
                        .description("Metadata-driven dynamic SQL query engine. " +
                                     "Build, validate, and execute queries using logical entity/field names — no SQL required.")
                        .version("1.0.0"));
    }
}
