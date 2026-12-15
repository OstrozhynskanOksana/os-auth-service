package com.onlinestore.auth.service.security;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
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
