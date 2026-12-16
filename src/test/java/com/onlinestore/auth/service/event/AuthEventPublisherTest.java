package com.onlinestore.auth.service.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
class AuthEventPublisherTest {

    private static final String TOPIC = "user-registered";
    private static final String KEY = "42";
    private static final String PAYLOAD = "{\"userId\":42}";

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;
    @Mock
    private OutboxEventRepository outboxEventRepository;
    @InjectMocks
    private AuthEventPublisher publisher;

    @Test
    void publishUserRegistered_whenSendSucceeds_deletesEvent() {
        OutboxEventEntity event = event(1L, KEY, PAYLOAD);
        when(outboxEventRepository.findTop100ByAttemptsLessThanOrderByIdAsc(
                AuthEventPublisher.MAX_ATTEMPTS)).thenReturn(List.of(event));
        when(kafkaTemplate.send(TOPIC, KEY, PAYLOAD))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisher.publishUserRegistered();

        verify(outboxEventRepository).delete(event);
    }

    @Test
    void publishUserRegistered_whenSendFails_incrementsAttempts() {
        OutboxEventEntity event = event(1L, KEY, PAYLOAD);
        when(outboxEventRepository.findTop100ByAttemptsLessThanOrderByIdAsc(
                AuthEventPublisher.MAX_ATTEMPTS)).thenReturn(List.of(event));
        when(kafkaTemplate.send(TOPIC, KEY, PAYLOAD))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker down")));

        publisher.publishUserRegistered();

        assertThat(event.getAttempts()).isEqualTo(1);
        verify(outboxEventRepository, never()).delete(event);
    }

    @Test
    void publishUserRegistered_whenLastAttemptFails_setsAttemptsToMax() {
        OutboxEventEntity event = event(1L, KEY, PAYLOAD);
        event.setAttempts(AuthEventPublisher.MAX_ATTEMPTS - 1);
        when(outboxEventRepository.findTop100ByAttemptsLessThanOrderByIdAsc(
                AuthEventPublisher.MAX_ATTEMPTS)).thenReturn(List.of(event));
        when(kafkaTemplate.send(TOPIC, KEY, PAYLOAD))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker down")));

        publisher.publishUserRegistered();

        assertThat(event.getAttempts()).isEqualTo(AuthEventPublisher.MAX_ATTEMPTS);
        verify(outboxEventRepository, never()).delete(event);
    }

    @Test
    void publishUserRegistered_whenThreadIsInterrupted_stopsAndKeepsInterruptFlag() {
        OutboxEventEntity firstEvent = event(1L, "1", "{\"userId\":1}");
        OutboxEventEntity secondEvent = event(2L, "2", "{\"userId\":2}");
        when(outboxEventRepository.findTop100ByAttemptsLessThanOrderByIdAsc(
                AuthEventPublisher.MAX_ATTEMPTS)).thenReturn(List.of(firstEvent, secondEvent));
        when(kafkaTemplate.send(TOPIC, "1", "{\"userId\":1}"))
                .thenReturn(new CompletableFuture<>());

        Thread.currentThread().interrupt();
        boolean interrupted;
        try {
            publisher.publishUserRegistered();
        } finally {
            interrupted = Thread.interrupted();
        }

        assertThat(interrupted).isTrue();
        assertThat(firstEvent.getAttempts()).isZero();
        verify(outboxEventRepository, never()).delete(firstEvent);
        verify(kafkaTemplate, never()).send(TOPIC, "2", "{\"userId\":2}");
    }

    @Test
    void publishUserRegistered_whenEventIsAtMaxAttempts_doesNotSendEvent() {
        when(outboxEventRepository.findTop100ByAttemptsLessThanOrderByIdAsc(
                AuthEventPublisher.MAX_ATTEMPTS)).thenReturn(List.of());

        publisher.publishUserRegistered();

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void publishUserRegistered_whenSeveralEventsArePending_sendsEventsInIdOrder() {
        OutboxEventEntity firstEvent = event(1L, "1", "{\"userId\":1}");
        OutboxEventEntity secondEvent = event(2L, "2", "{\"userId\":2}");
        when(outboxEventRepository.findTop100ByAttemptsLessThanOrderByIdAsc(
                AuthEventPublisher.MAX_ATTEMPTS)).thenReturn(List.of(firstEvent, secondEvent));
        when(kafkaTemplate.send(TOPIC, "1", "{\"userId\":1}"))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(kafkaTemplate.send(TOPIC, "2", "{\"userId\":2}"))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisher.publishUserRegistered();

        InOrder order = inOrder(kafkaTemplate);
        order.verify(kafkaTemplate).send(TOPIC, "1", "{\"userId\":1}");
        order.verify(kafkaTemplate).send(TOPIC, "2", "{\"userId\":2}");
    }

    private static OutboxEventEntity event(Long id, String key, String payload) {
        OutboxEventEntity event = new OutboxEventEntity();
        event.setId(id);
        event.setMessageKey(key);
        event.setPayload(payload);
        return event;
    }
}
