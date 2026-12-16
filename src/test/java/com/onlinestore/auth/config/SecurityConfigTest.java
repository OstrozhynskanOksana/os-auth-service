package com.onlinestore.auth.config;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onlinestore.auth.service.AuthService;
import com.onlinestore.auth.service.security.CookieAuthorizationRequestRepository;
import com.onlinestore.auth.service.security.Oauth2LoginSuccessHandler;
import com.onlinestore.auth.web.AuthController;
import com.onlinestore.auth.web.dto.AuthDtoResponse;
import com.onlinestore.auth.web.dto.LoginDtoRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, CookieAuthorizationRequestRepository.class})
@TestPropertySource(properties = {
    "spring.security.oauth2.client.registration.google.client-id=test-client-id",
    "spring.security.oauth2.client.registration.google.client-secret=test-client-secret",
    "jwt.secret=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ="
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private Oauth2LoginSuccessHandler successHandler;

    @Test
    void login_whenRequestHasNoJwtAndNoCsrfToken_returnsOk() throws Exception {
        when(authService.login(new LoginDtoRequest("user@example.com", "password123")))
                .thenReturn(new AuthDtoResponse("user@example.com", "jwt"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedEndpoint_whenRequestHasNoJwt_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void oauth2Authorization_whenProviderIsGoogle_returnsRedirectToGoogle() throws Exception {
        mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("https://accounts.google.com/**"));
    }

    @Test
    void oauth2Callback_whenCodeIsInvalid_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/login/oauth2/code/google")
                        .param("code", "code")
                        .param("state", "state"))
                .andExpect(status().isUnauthorized());
    }
}
