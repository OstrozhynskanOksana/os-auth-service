package com.onlinestore.auth.service.security;

import com.onlinestore.auth.data.entity.UserEntity;
import com.onlinestore.auth.service.AuthService;
import com.onlinestore.auth.service.exceptions.EmailAlreadyExistsException;
import com.onlinestore.auth.web.dto.AuthDtoResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class Oauth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final AuthService authService;
    private final JwtService jwtService;
    private final JsonMapper jsonMapper;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
        String email = oauth2User.getAttribute("email");
        Object emailVerified = oauth2User.getAttribute("email_verified");

        if (email == null || !Boolean.TRUE.equals(emailVerified)) {
            log.warn("OAuth2 login rejected: email missing or not verified, providerId={}",
                    oauth2User.getName());
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        UserEntity user;
        try {
            user = authService.findOrRegisterOauth2User(email, oauth2User.getName());
        } catch (EmailAlreadyExistsException exception) {
            Optional<UserEntity> existing = authService.findOauth2User(oauth2User.getName());
            if (existing.isEmpty()) {
                log.warn("OAuth2 login rejected, email already registered with another provider: "
                        + "providerId={}", oauth2User.getName());
                response.sendError(HttpServletResponse.SC_CONFLICT);
                return;
            }
            user = existing.get();
        }

        final String jwt = jwtService.generateToken(user);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        log.info("OAuth2 login succeeded: userId={}", user.getId());

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        jsonMapper.writeValue(
                response.getOutputStream(),
                new AuthDtoResponse(user.getEmail(), jwt));
    }
}
