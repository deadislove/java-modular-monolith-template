package com.davidskyspace.modularmonolith.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("java-modular-monolith-template API")
                .description("Modular Monolith template (Spring Boot) — feature-package based, deliberately without Clean Architecture/DDD layering")
                .version("v0.0.1")
                .contact(new Contact().name("Ta-Wei Lin")
                        .url("https://www.linkedin.com/in/da-wei-lin-689a35107/"))
                .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")));
    }
}
