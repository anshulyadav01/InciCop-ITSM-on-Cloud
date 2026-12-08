package com.incicop.identity.security;

import com.incicop.identity.config.JwtProperties;
import com.incicop.identity.entity.Role;
import com.incicop.identity.entity.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    @Test
    void generatesAndParsesTokenClaims() {
        JwtProperties props = new JwtProperties();
        props.setSecret("unit-test-secret-key-with-at-least-thirty-two-bytes-length");
        props.setExpirationMs(60000L);

        JwtTokenProvider provider = new JwtTokenProvider(props);
        User user = new User();
        user.setId(42L);
        user.setFullName("Bob Engineer");
        user.setEmail("bob@example.com");
        user.setRole(Role.ENGINEER);

        String token = provider.generateToken(user);

        assertThat(provider.validateToken(token)).isTrue();
        AuthenticatedUser parsed = provider.parseToken(token);
        assertThat(parsed.userId()).isEqualTo(42L);
        assertThat(parsed.fullName()).isEqualTo("Bob Engineer");
        assertThat(parsed.email()).isEqualTo("bob@example.com");
        assertThat(parsed.role()).isEqualTo(Role.ENGINEER);
    }

    @Test
    void rejectsTamperedToken() {
        JwtProperties props = new JwtProperties();
        props.setSecret("unit-test-secret-key-with-at-least-thirty-two-bytes-length");
        props.setExpirationMs(60000L);
        JwtTokenProvider provider = new JwtTokenProvider(props);

        assertThat(provider.validateToken("invalid.jwt.token")).isFalse();
    }
}
