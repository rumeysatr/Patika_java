package com.patika.onlinecv.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI patikaCvOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("PatikaCV API")
                        .version("1.0.0")
                        .description("Read-only HR reporting endpoints for the PatikaCV Spring Boot project. "
                                + "Authenticate as the HR administrator in the browser (or send the session "
                                + "cookie) before calling /api/v1/admin/**."));
    }
}
