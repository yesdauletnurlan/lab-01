package org.example.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.spec.SecretKeySpec;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TokenServiceTest {

    private static final String TEST_SECRET = "test-secret-key-for-jwt-testing-32chars!!";

    @Test
    void tokenIsSignedAndDecodable() {
        JwtEncoder encoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(TEST_SECRET.getBytes())
        );

// Явно указываем алгоритм HS256
        JwsHeader headers = JwsHeader.with(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build();
        JwtDecoder decoder = NimbusJwtDecoder.withSecretKey(
                new SecretKeySpec(TEST_SECRET.getBytes(), "HmacSHA256")
        ).build();

        TokenService service = new TokenService(encoder);

        Authentication auth = new UsernamePasswordAuthenticationToken(
                "senior",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_SENIOR"))
        );

        String token = service.generateToken(auth);
        Jwt jwt = decoder.decode(token);

        assertEquals("senior", jwt.getSubject());
        assertEquals("jira", jwt.getClaim("iss"));
        assertEquals(List.of("SENIOR"), jwt.getClaim("roles"));
        assertNotNull(jwt.getExpiresAt());
        assertTrue(jwt.getExpiresAt().isAfter(java.time.Instant.now()));
    }
}