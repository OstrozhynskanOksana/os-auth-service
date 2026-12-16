package com.onlinestore.auth.service.event;

import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthEventScheduler {
    private final AuthEventPublisher publisher;

    @Scheduled(fixedDelay = 5, timeUnit = TimeUnit.MINUTES)
    public void publishPendingEvent() {
        publisher.publishUserRegistered();

    }
}
