package com.patika.jobfinder.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI patikaJobsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("PatikaJobs API")
                        .version("1.0.0")
                        .description("Read-only company reporting endpoints for the PatikaJobs Spring Boot project. "
                                + "Authenticate as the company administrator in the browser (or send the session "
                                + "cookie) before calling /api/v1/admin/**."));
    }
}
