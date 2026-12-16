package com.onlinestore.auth.web.annotation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PasswordValidator.class)
public @interface ValidPassword {
    String message() default "Password must contain at least"
            + " one digit, one capital letter, one special character and be at least 8 characters ";

    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
