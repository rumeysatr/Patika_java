package com.patika.atm.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI patikaBankOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("PatikaBank ATM API")
                        .version("1.0.0")
                        .description("Read-only administrative reporting endpoints for the PatikaBank "
                                + "Spring Boot ATM project. Authenticate as the bank administrator in the "
                                + "browser (or send the session cookie) before calling /api/v1/admin/**."));
    }
}
