package com.onlinestore.auth.service;

import com.onlinestore.auth.data.UserRepository;
import com.onlinestore.auth.data.entity.AuthProvider;
import com.onlinestore.auth.data.entity.UserEntity;
import com.onlinestore.auth.service.event.OutboxEventEntity;
import com.onlinestore.auth.service.event.OutboxEventRepository;
import com.onlinestore.auth.service.event.UserRegisteredEvent;
import com.onlinestore.auth.service.exceptions.EmailAlreadyExistsException;
import com.onlinestore.auth.service.exceptions.InvalidCredentialsException;
import com.onlinestore.auth.service.security.JwtService;
import com.onlinestore.auth.web.dto.AuthDtoResponse;
import com.onlinestore.auth.web.dto.LoginDtoRequest;
import com.onlinestore.auth.web.dto.RegisterDtoRequest;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public AuthDtoResponse register(RegisterDtoRequest request) {
        UserEntity entity = new UserEntity();
        entity.setEmail(normalizeEmail(request.email()));
        entity.setPassword(passwordEncoder.encode(request.password()));

        UserEntity saved = saveAndPublishNewUser(entity);

        return new AuthDtoResponse(saved.getEmail(), jwtService.generateToken(saved));
    }

    @Transactional(readOnly = true)
    public AuthDtoResponse login(LoginDtoRequest request) {
        UserEntity entity = userRepository.findByEmail(normalizeEmail(request.email()))
                .orElseThrow(() -> {
                    log.warn("Login failed: unknown email");
                    return new InvalidCredentialsException();
                });

        if (entity.getPassword() == null
                || !passwordEncoder.matches(request.password(), entity.getPassword())) {
            log.warn("Login failed: wrong password for userId={}", entity.getId());
            throw new InvalidCredentialsException();
        }

        log.info("User logged in: userId={}", entity.getId());
        return new AuthDtoResponse(entity.getEmail(), jwtService.generateToken(entity));
    }

    @Transactional
    public UserEntity findOrRegisterOauth2User(String email, String providerId) {
        return userRepository.findByProviderAndProviderId(AuthProvider.GOOGLE, providerId)
                .map(user -> syncEmail(user, normalizeEmail(email)))
                .orElseGet(() -> registerOauth2User(email, providerId));
    }

    @Transactional(readOnly = true)
    public Optional<UserEntity> findOauth2User(String providerId) {
        return userRepository.findByProviderAndProviderId(AuthProvider.GOOGLE, providerId);
    }

    private UserEntity syncEmail(UserEntity user, String email) {
        if (user.getEmail().equals(email)) {
            return user;
        }
        if (userRepository.existsByEmail(email)) {
            log.warn("OAuth2 email change rejected, email already taken: userId={}", user.getId());
            throw new EmailAlreadyExistsException();
        }
        log.info("OAuth2 user email changed: userId={}", user.getId());
        user.setEmail(email);
        return user;
    }

    private UserEntity registerOauth2User(String email, String providerId) {
        UserEntity entity = new UserEntity();
        entity.setEmail(normalizeEmail(email));
        entity.setProvider(AuthProvider.GOOGLE);
        entity.setProviderId(providerId);

        return saveAndPublishNewUser(entity);
    }

    private UserEntity saveAndPublishNewUser(UserEntity entity) {
        if (userRepository.existsByEmail(entity.getEmail())) {
            log.warn("Registration rejected: email already exists, provider={}",
                    entity.getProvider());
            throw new EmailAlreadyExistsException();
        }

        try {
            UserEntity saved = userRepository.save(entity);
            OutboxEventEntity event = new OutboxEventEntity();
            UserRegisteredEvent userRegisteredEvent = new UserRegisteredEvent(
                    saved.getId(),
                    saved.getEmail(),
                    saved.getProvider(),
                    saved.getCreatedAt()
            );
            event.setMessageKey(String.valueOf(saved.getId()));
            event.setPayload(objectMapper.writeValueAsString(userRegisteredEvent));
            outboxEventRepository.save(event);

            log.info("User registered: userId={}, provider={}",
                    saved.getId(), saved.getProvider());
            return saved;
        } catch (DataIntegrityViolationException exception) {
            log.warn("Registration rejected: unique constraint violated, provider={}",
                    entity.getProvider(), exception);
            throw new EmailAlreadyExistsException();
        }
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
