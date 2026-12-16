package com.onlinestore.auth.service.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.onlinestore.auth.data.entity.MembershipTier;
import com.onlinestore.auth.data.entity.Role;
import com.onlinestore.auth.data.entity.UserEntity;
import com.onlinestore.auth.service.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final byte[] KEY_BYTES =
            "test-key-test-key-test-key-test-key".getBytes(StandardCharsets.UTF_8);
    private static final String SECRET = Encoders.BASE64.encode(KEY_BYTES);

    @Test
    void generateToken_whenUserIsGiven_returnsTokenWithUserClaims() {
        String token = new JwtService(SECRET, 3_600_000).generateToken(user());

        Claims claims = parse(token);

        assertThat(claims.getSubject()).isEqualTo("1");
        assertThat(claims.get("user")).isEqualTo("user@example.com");
        assertThat(claims.get("role")).isEqualTo("USER");
        assertThat(claims.get("tier")).isEqualTo("REGULAR");
        assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime())
                .isBetween(3_599_000L, 3_601_000L);
    }

    private static Claims parse(String token) {
        SecretKey key = Keys.hmacShaKeyFor(KEY_BYTES);
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    private static UserEntity user() {
        UserEntity user = new UserEntity();
        user.setId(1L);
        user.setEmail("user@example.com");
        user.setRole(Role.USER);
        user.setTier(MembershipTier.REGULAR);
        return user;
    }
}
