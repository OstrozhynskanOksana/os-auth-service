package com.onlinestore.auth.service.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mockStatic;

import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import javax.crypto.Mac;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

class CookieAuthorizationRequestRepositoryTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ=";
    private static final String COOKIE_NAME = CookieAuthorizationRequestRepository.COOKIE_NAME;

    private final CookieAuthorizationRequestRepository repository =
            new CookieAuthorizationRequestRepository(SECRET);

    @Test
    void loadAuthorizationRequest_whenCookieIsValid_returnsRequest() {
        OAuth2AuthorizationRequest authorizationRequest = authorizationRequest();
        MockHttpServletRequest request = requestWithCookie(savedCookieValue(authorizationRequest));

        OAuth2AuthorizationRequest loaded = repository.loadAuthorizationRequest(request);

        assertThat(loaded).usingRecursiveComparison().isEqualTo(authorizationRequest);
    }

    @Test
    void loadAuthorizationRequest_whenSignatureIsTampered_returnsNull() {
        String cookieValue = savedCookieValue(authorizationRequest());
        String data = cookieValue.substring(0, cookieValue.indexOf('.'));
        MockHttpServletRequest request = requestWithCookie(data + ".tamperedSignature");

        assertThat(repository.loadAuthorizationRequest(request)).isNull();
    }

    @Test
    void loadAuthorizationRequest_whenCookieIsMissing_returnsNull() {
        assertThat(repository.loadAuthorizationRequest(new MockHttpServletRequest())).isNull();
    }

    @Test
    void loadAuthorizationRequest_whenCookieHasNoSignature_returnsNull() {
        String cookieValue = savedCookieValue(authorizationRequest());
        String data = cookieValue.substring(0, cookieValue.indexOf('.'));
        MockHttpServletRequest request = requestWithCookie(data);

        assertThat(repository.loadAuthorizationRequest(request)).isNull();
    }

    @Test
    void loadAuthorizationRequest_whenSignedDataIsNotSerializedRequest_returnsNull()
            throws Exception {
        String data = Base64.getUrlEncoder()
                .encodeToString("not a serialized request".getBytes(StandardCharsets.UTF_8));
        MockHttpServletRequest request = requestWithCookie(data + "." + sign(data));

        assertThat(repository.loadAuthorizationRequest(request)).isNull();
    }

    @Test
    void saveAuthorizationRequest_whenSigningFails_throwsIllegalStateException() {
        OAuth2AuthorizationRequest authorizationRequest = authorizationRequest();
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        try (MockedStatic<Mac> mac = mockStatic(Mac.class)) {
            mac.when(() -> Mac.getInstance("HmacSHA256"))
                    .thenThrow(new NoSuchAlgorithmException("HmacSHA256"));

            assertThatThrownBy(() -> repository.saveAuthorizationRequest(
                    authorizationRequest, request, response))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Could not sign cookie")
                    .hasCauseInstanceOf(NoSuchAlgorithmException.class);
        }
    }

    @Test
    void saveAuthorizationRequest_whenRequestIsGiven_setsHttpOnlySecureShortLivedCookie() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        repository.saveAuthorizationRequest(
                authorizationRequest(), new MockHttpServletRequest(), response);

        Cookie cookie = response.getCookie(COOKIE_NAME);
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSecure()).isTrue();
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(cookie.getMaxAge()).isEqualTo(180);
    }

    @Test
    void saveAuthorizationRequest_whenRequestIsNull_deletesCookie() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        repository.saveAuthorizationRequest(null, new MockHttpServletRequest(), response);

        Cookie cookie = response.getCookie(COOKIE_NAME);
        assertThat(cookie).isNotNull();
        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.getMaxAge()).isZero();
    }

    @Test
    void removeAuthorizationRequest_whenCookieExists_returnsRequestAndDeletesCookie() {
        OAuth2AuthorizationRequest authorizationRequest = authorizationRequest();
        MockHttpServletRequest request = requestWithCookie(savedCookieValue(authorizationRequest));
        MockHttpServletResponse response = new MockHttpServletResponse();

        OAuth2AuthorizationRequest removed =
                repository.removeAuthorizationRequest(request, response);

        assertThat(removed).usingRecursiveComparison().isEqualTo(authorizationRequest);
        Cookie cookie = response.getCookie(COOKIE_NAME);
        assertThat(cookie).isNotNull();
        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.getMaxAge()).isZero();
    }

    private String savedCookieValue(OAuth2AuthorizationRequest authorizationRequest) {
        MockHttpServletResponse response = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(
                authorizationRequest, new MockHttpServletRequest(), response);
        return response.getCookie(COOKIE_NAME).getValue();
    }

    private static String sign(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)));
        byte[] signature = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().encodeToString(signature);
    }

    private static MockHttpServletRequest requestWithCookie(String value) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(COOKIE_NAME, value));
        return request;
    }

    private static OAuth2AuthorizationRequest authorizationRequest() {
        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                .clientId("test-client-id")
                .redirectUri("http://localhost:8081/login/oauth2/code/google")
                .state("test-state")
                .build();
    }
}
