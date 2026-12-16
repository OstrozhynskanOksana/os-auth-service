package com.onlinestore.auth.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginDtoRequest(@Schema(example = "user@example.com")
                              @NotBlank(message = "must not be blank")
                              String email,
                              @Schema(example = "password123")
                              @NotBlank(message = "must not be blank")
                              String password) {
}
