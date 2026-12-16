package com.onlinestore.auth.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Auth Service API",
        version = "v1",
        description = "Registration and login with email/password. Returns a JWT."))
public class OpenApiConfig {
}
