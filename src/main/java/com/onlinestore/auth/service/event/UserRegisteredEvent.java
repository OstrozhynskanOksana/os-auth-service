package com.onlinestore.auth.service.event;

import com.onlinestore.auth.data.entity.AuthProvider;
import java.time.Instant;

public record UserRegisteredEvent(Long userId,
                                  String email,
                                  AuthProvider provider,
                                  Instant createdAt) {
}
