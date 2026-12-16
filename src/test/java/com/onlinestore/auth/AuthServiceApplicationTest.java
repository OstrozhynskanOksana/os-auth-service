package com.onlinestore.auth;

import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

class AuthServiceApplicationTest {

    @Test
    void main_whenCalled_runsSpringApplication() {
        String[] args = {"--server.port=0"};

        try (MockedStatic<SpringApplication> springApplication =
                     mockStatic(SpringApplication.class)) {
            AuthServiceApplication.main(args);

            springApplication.verify(
                    () -> SpringApplication.run(AuthServiceApplication.class, args));
        }
    }
}
