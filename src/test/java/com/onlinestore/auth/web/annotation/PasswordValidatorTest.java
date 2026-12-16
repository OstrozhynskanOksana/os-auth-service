package com.onlinestore.auth.web.annotation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class PasswordValidatorTest {
    private static final List<String> BAD_PASSWORD = List.of(
            "123aaaaaaaaaa", "", "1ab", "b&Aaaaaaaaaaa", "&^(aaaaaaa)");
    private static final List<String> GOOD_PASSWORD = List.of("1Aa&sdfghjk", "Password45#");

    @InjectMocks
    private PasswordValidator passwordValidator;

    @ParameterizedTest
    @FieldSource("BAD_PASSWORD")
    @NullAndEmptySource
    void isValid_whenPasswordIsInvalid_returnsFalse(String password) {
        assertThat(passwordValidator.isValid(password, null)).isFalse();
    }

    @ParameterizedTest
    @FieldSource("GOOD_PASSWORD")
    void isValid_whenPasswordIsValid_returnsTrue(String password) {
        assertThat(passwordValidator.isValid(password, null)).isTrue();
    }

}
