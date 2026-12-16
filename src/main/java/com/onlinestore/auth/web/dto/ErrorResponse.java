package com.onlinestore.auth.web.dto;

import java.time.Instant;
import org.springframework.http.HttpStatus;

public record ErrorResponse(HttpStatus status, String message, Instant timestamp) {
}
