package com.onlinestore.auth.service.exceptions;

import org.springframework.http.HttpStatus;

public class EmailAlreadyExistsException extends BaseException {

    public EmailAlreadyExistsException() {
        super("User already exists", HttpStatus.CONFLICT);
    }
}
