package com.onlinestore.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onlinestore.auth.data.UserRepository;
import com.onlinestore.auth.data.entity.AuthProvider;
import com.onlinestore.auth.data.entity.Role;
import com.onlinestore.auth.data.entity.UserEntity;
import com.onlinestore.auth.service.event.OutboxEventEntity;
import com.onlinestore.auth.service.event.OutboxEventRepository;
import com.onlinestore.auth.service.exceptions.EmailAlreadyExistsException;
import com.onlinestore.auth.service.exceptions.InvalidCredentialsException;
import com.onlinestore.auth.service.security.JwtService;
import com.onlinestore.auth.web.dto.AuthDtoResponse;
import com.onlinestore.auth.web.dto.LoginDtoRequest;
import com.onlinestore.auth.web.dto.RegisterDtoRequest;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "user@example.com";
    private static final String NEW_EMAIL = "new@example.com";
    private static final String PASSWORD = "password123";
    private static final long USER_ID = 42L;

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private OutboxEventRepository outboxEventRepository;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();
    @InjectMocks
    private AuthService authService;

    @Test
    void register_whenEmailIsNotRegistered_returnsToken() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn("hash");
        when(userRepository.save(any())).thenAnswer(call -> withId(call.getArgument(0)));
        when(jwtService.generateToken(any())).thenReturn("jwt");

        AuthDtoResponse response =
                authService.register(new RegisterDtoRequest("User@Example.com", PASSWORD));

        assertThat(response).isEqualTo(new AuthDtoResponse(EMAIL, "jwt"));
        ArgumentCaptor<UserEntity> saved = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(saved.getValue().getPassword()).isEqualTo("hash");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(saved.getValue().getProvider()).isEqualTo(AuthProvider.LOCAL);
        assertUserRegisteredEventSaved();
    }

    @Test
    void register_whenEmailAlreadyExists_throwsEmailAlreadyExistsException() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);
        RegisterDtoRequest request = new RegisterDtoRequest(EMAIL, PASSWORD);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_whenUniqueConstraintIsViolated_throwsEmailAlreadyExistsException() {
        when(userRepository.save(any()))
                .thenThrow(new DataIntegrityViolationException("duplicate"));
        RegisterDtoRequest request = new RegisterDtoRequest(EMAIL, PASSWORD);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verify(outboxEventRepository, never()).save(any());
    }

    @Test
    void login_whenCredentialsAreValid_returnsToken() {
        UserEntity user = user("hash");
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, "hash")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("jwt");

        AuthDtoResponse response =
                authService.login(new LoginDtoRequest("USER@example.com", PASSWORD));

        assertThat(response).isEqualTo(new AuthDtoResponse(EMAIL, "jwt"));
    }

    @Test
    void login_whenPasswordIsWrong_throwsInvalidCredentialsException() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user("hash")));
        LoginDtoRequest request = new LoginDtoRequest(EMAIL, PASSWORD);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_whenUserHasNoPassword_throwsInvalidCredentialsException() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user(null)));
        LoginDtoRequest request = new LoginDtoRequest(EMAIL, PASSWORD);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void login_whenEmailIsNotRegistered_throwsInvalidCredentialsException() {
        LoginDtoRequest request = new LoginDtoRequest(EMAIL, PASSWORD);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void findOrRegisterOauth2User_whenUserExistsWithSameEmail_returnsUserWithoutChanges() {
        UserEntity user = user(null);
        when(userRepository.findByProviderAndProviderId(AuthProvider.GOOGLE, "google-id"))
                .thenReturn(Optional.of(user));

        assertThat(authService.findOrRegisterOauth2User(EMAIL, "google-id")).isSameAs(user);
        assertThat(user.getEmail()).isEqualTo(EMAIL);
        verify(userRepository, never()).existsByEmail(EMAIL);
        verify(userRepository, never()).save(user);
    }

    @Test
    void findOrRegisterOauth2User_whenGoogleEmailChanged_updatesEmail() {
        UserEntity user = user(null);
        when(userRepository.findByProviderAndProviderId(AuthProvider.GOOGLE, "google-id"))
                .thenReturn(Optional.of(user));
        when(userRepository.existsByEmail(NEW_EMAIL)).thenReturn(false);

        UserEntity result = authService.findOrRegisterOauth2User(NEW_EMAIL, "google-id");

        assertThat(result.getEmail()).isEqualTo(NEW_EMAIL);
    }

    @Test
    void findOrRegisterOauth2User_whenChangedEmailIsTaken_throwsEmailAlreadyExistsException() {
        UserEntity user = user(null);
        when(userRepository.findByProviderAndProviderId(AuthProvider.GOOGLE, "google-id"))
                .thenReturn(Optional.of(user));
        when(userRepository.existsByEmail(NEW_EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> authService.findOrRegisterOauth2User(NEW_EMAIL, "google-id"))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    void findOrRegisterOauth2User_whenUserIsNew_savesUserAndOutboxEvent() {
        when(userRepository.save(any())).thenAnswer(call -> withId(call.getArgument(0)));

        UserEntity user = authService.findOrRegisterOauth2User("User@Example.com", "google-id");

        verify(userRepository).save(user);
        assertThat(user.getEmail()).isEqualTo(EMAIL);
        assertThat(user.getProvider()).isEqualTo(AuthProvider.GOOGLE);
        assertThat(user.getProviderId()).isEqualTo("google-id");
        assertUserRegisteredEventSaved();
    }

    @Test
    void findOrRegisterOauth2User_whenEmailIsTaken_throwsEmailAlreadyExistsException() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> authService.findOrRegisterOauth2User(EMAIL, "google-id"))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    void findOauth2User_whenUserExists_returnsUser() {
        UserEntity user = user(null);
        when(userRepository.findByProviderAndProviderId(AuthProvider.GOOGLE, "google-id"))
                .thenReturn(Optional.of(user));

        assertThat(authService.findOauth2User("google-id")).containsSame(user);
    }

    private void assertUserRegisteredEventSaved() {
        ArgumentCaptor<OutboxEventEntity> event = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxEventRepository).save(event.capture());
        assertThat(event.getValue().getMessageKey()).isEqualTo(String.valueOf(USER_ID));
        assertThat(event.getValue().getPayload())
                .contains("\"userId\":" + USER_ID)
                .contains(EMAIL);
    }

    private static UserEntity withId(UserEntity user) {
        user.setId(USER_ID);
        return user;
    }

    private static UserEntity user(String password) {
        UserEntity user = new UserEntity();
        user.setEmail(EMAIL);
        user.setPassword(password);
        return user;
    }
}
