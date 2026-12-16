package com.onlinestore.auth.service.event;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthEventSchedulerTest {

    @Mock
    private AuthEventPublisher publisher;
    @InjectMocks
    private AuthEventScheduler scheduler;

    @Test
    void publishPendingEvent_whenCalled_publishesUserRegisteredEvents() {
        scheduler.publishPendingEvent();

        verify(publisher).publishUserRegistered();
    }
}
