package org.example.services;

import org.example.config.JwtConfig;
import org.example.dto.LoginResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.SecretKey;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtEncoder jwtEncoder;
    private JwtDecoder jwtDecoder;
    private JwtService jwtService;

    @BeforeEach
    void setUp() {

        byte[] key = new byte[32];

        new SecureRandom().nextBytes(key);

        String secret = Base64.getEncoder()
                .encodeToString(key);

        JwtConfig config = new JwtConfig();

        SecretKey secretKey = config.jwtSecretKey(secret);

        jwtEncoder = config.jwtEncoder(secretKey);
        jwtDecoder = config.jwtDecoder(secretKey);

        jwtService = new JwtService(jwtEncoder, 3600);
    }

    private Authentication createAuthentication() {

        return new UsernamePasswordAuthenticationToken(
                "testuser",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Test
    void shouldGenerateValidJwt() {

        LoginResponse response =
                jwtService.generateToken(createAuthentication());

        Jwt jwt = jwtDecoder.decode(response.accessToken());

        assertEquals("testuser", jwt.getSubject());
        assertEquals("opsflow", jwt.getClaimAsString("iss"));
        assertEquals("Bearer", response.tokenType());
        assertEquals(3600, response.expiresIn());
    }

    @Test
    void shouldIncludeUserRolesInJwt() {

        LoginResponse response =
                jwtService.generateToken(createAuthentication());

        Jwt jwt = jwtDecoder.decode(response.accessToken());

        assertEquals(
                List.of("ROLE_USER"),
                jwt.getClaimAsStringList("roles")
        );
    }

    @Test
    void shouldRejectExpiredJwt() {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("opsflow")
                .subject("testuser")
                .issuedAt(now.minusSeconds(7200))
                .expiresAt(now.minusSeconds(3600))
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String expiredToken = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(expiredToken)
        );
    }

    @Test
    void shouldRejectTamperedJwt() {

        LoginResponse response =
                jwtService.generateToken(createAuthentication());

        String[] parts = response.accessToken().split("\\.");

        String signature = parts[2];

        char replacement = signature.charAt(0) == 'A'
                ? 'B'
                : 'A';

        String tamperedSignature =
                replacement + signature.substring(1);

        String tamperedToken =
                parts[0] + "." +
                        parts[1] + "." +
                        tamperedSignature;

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(tamperedToken)
        );
    }

    @Test
    void shouldRejectMalformedJwt() {

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode("invalid-token")
        );
    }
}