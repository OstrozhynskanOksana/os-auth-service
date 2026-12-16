package com.onlinestore.auth.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.onlinestore.auth.web.annotation.ValidEmail;
import com.onlinestore.auth.web.annotation.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

public record RegisterDtoRequest(@Schema(example = "user@example.com")
                                 @Size(max = 255)
                                 @ValidEmail
                                 String email,

                                 @Schema(description = "At least 8 characters, at most 72 bytes; "
                                         + "must contain a digit, a lowercase and an uppercase "
                                         + "letter and a special character",
                                         example = "Password123!")
                                 @ValidPassword
                                 String password) {

    @JsonIgnore
    @AssertTrue(message = "password must be at most 72 bytes")
    public boolean isPasswordWithinLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
