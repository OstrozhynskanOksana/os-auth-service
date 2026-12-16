package com.onlinestore.auth.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import org.junit.jupiter.api.Test;

class OpenApiConfigTest {

    @Test
    void openApiDefinition_whenRead_returnsAuthServiceApiInfo() {
        OpenAPIDefinition definition =
                new OpenApiConfig().getClass().getAnnotation(OpenAPIDefinition.class);

        assertThat(definition.info().title()).isEqualTo("Auth Service API");
        assertThat(definition.info().version()).isEqualTo("v1");
    }
}
