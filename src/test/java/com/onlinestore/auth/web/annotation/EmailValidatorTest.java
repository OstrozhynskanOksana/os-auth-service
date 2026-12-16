package com.onlinestore.auth.web.annotation;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import java.util.List;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class EmailValidatorTest {
    private static final List<String> BAD_EMAIL = List.of(
            "123@.", "", "@gmail.com", "email.c", "email@gmail.c");
    private static final List<String> GOOD_EMAIL = List.of(
            "email@gmail.com", "validatedEmail@gmail.com");

    @InjectMocks
    private EmailValidator emailValidator;

    @ParameterizedTest
    @FieldSource("BAD_EMAIL")
    @NullAndEmptySource
    void isValid_whenEmailIsInvalid_returnsFalse(String email) {
        assertThat(emailValidator.isValid(email, null)).isFalse();
    }

    @ParameterizedTest
    @FieldSource("GOOD_EMAIL")
    void isValid_whenEmailIsValid_returnsTrue(String email) {
        assertThat(emailValidator.isValid(email, null)).isTrue();
    }
}
