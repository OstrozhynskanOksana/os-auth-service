package com.onlinestore.auth.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AuthDtoResponse(@Schema(example = "user@example.com")
                              String email,
                              @Schema(description = "JWT, valid for 1 hour",
                                      example = "eyJhbGciOiJIUzI1NiJ9...")
                              String jwt) {
}
