package com.onlinestore.auth.web.dto;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

class RegisterDtoRequestTest {
    private static final List<String> BAD_PASSWORD = List.of(
            "123aaaaaaaaaa", "1ab", "b&Aaaaaaaaaaa", "&^(aaaaaaa)");
    private static final List<String> GOOD_PASSWORD = List.of("1Aa&sdfghjk", "Password45#");

    private static final List<String> BAD_EMAIL = List.of(
            "123@.", "", "@gmail.com", "email.c", "email@gmail.c");
    private static final List<String> GOOD_EMAIL = List.of(
            "email@gmail.com", "validatedEmail@gmail.com");

    @ParameterizedTest
    @FieldSource("BAD_PASSWORD")
    @NullAndEmptySource
    void validate_whenPasswordIsInvalid_returnsViolations(String password) {
        assertThat(isValidPassword(password)).isFalse();
    }

    @ParameterizedTest
    @FieldSource("GOOD_PASSWORD")
    void validate_whenPasswordIsValid_returnsNoViolations(String password) {
        assertThat(isValidPassword(password)).isTrue();
    }

    @ParameterizedTest
    @FieldSource("BAD_EMAIL")
    @NullAndEmptySource
    void validate_whenEmailIsInvalid_returnsViolations(String email) {
        assertThat(isValidEmail(email)).isFalse();
    }

    @ParameterizedTest
    @FieldSource("GOOD_EMAIL")
    void validate_whenEmailIsValid_returnsNoViolations(String email) {
        assertThat(isValidEmail(email)).isTrue();
    }

    @Test
    void validate_whenPasswordIs72Bytes_returnsNoViolations() {
        assertThat(isValidPassword("Aa1!" + "a".repeat(68))).isTrue();
    }

    @Test
    void validate_whenPasswordIsOver72Bytes_returnsViolations() {
        // 39 characters, but 74 bytes in UTF-8
        assertThat(isValidPassword("Aa1!" + "я".repeat(35))).isFalse();
    }

    private static boolean isValidPassword(String password) {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            return validator.validate(new RegisterDtoRequest("user@example.com", password))
                    .isEmpty();
        }
    }

    private static boolean isValidEmail(String email) {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            return validator.validate(new RegisterDtoRequest(email, "Password123!"))
                    .isEmpty();
        }
    }
}
