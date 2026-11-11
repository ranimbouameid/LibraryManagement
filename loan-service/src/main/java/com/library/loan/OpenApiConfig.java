package com.library.loan;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        // "/" = même origine que la page Swagger (donc la gateway quand on passe par elle)
        return new OpenAPI().servers(List.of(new Server().url("/")));
    }
}