package com.onlinestore.auth.service.event;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthEventPublisher {

    static final int MAX_ATTEMPTS = 5;
    private static final String USER_REGISTERED_TOPIC = "user-registered";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public void publishUserRegistered() {
        List<OutboxEventEntity> events =
                outboxEventRepository.findTop100ByAttemptsLessThanOrderByIdAsc(MAX_ATTEMPTS);

        for (OutboxEventEntity event : events) {
            try {
                kafkaTemplate.send(USER_REGISTERED_TOPIC, event.getMessageKey(), event.getPayload())
                        .get(10, TimeUnit.SECONDS);
                outboxEventRepository.delete(event);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException exception) {
                event.setAttempts(event.getAttempts() + 1);
                if (event.getAttempts() >= MAX_ATTEMPTS) {
                    log.error("Giving up on outbox event id={} after {} attempts",
                            event.getId(), event.getAttempts(), exception);
                } else {
                    log.warn("Failed to publish outbox event id={}, attempt={}",
                            event.getId(), event.getAttempts(), exception);
                }
            }
        }
    }
}
