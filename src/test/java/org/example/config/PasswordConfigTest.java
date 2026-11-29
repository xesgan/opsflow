package org.example.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordConfigTest {

    private final PasswordEncoder passwordEncoder =
            new PasswordConfig().passwordEncoder();

    @Test
    void shouldEncodePasswordWithoutStoringPlainText() {
        String password = "test-password";

        String encodedPassword = passwordEncoder.encode(password);

        assertNotEquals(password, encodedPassword);
    }

    @Test
    void shouldMatchCorrectPassword() {
        String password = "test-password";
        String encodedPassword = passwordEncoder.encode(password);

        assertTrue(passwordEncoder.matches(password, encodedPassword));
    }

    @Test
    void shouldRejectIncorrectPassword() {
        String encodedPassword = passwordEncoder.encode("test-password");

        assertFalse(passwordEncoder.matches("wrong-password", encodedPassword));
    }

    @Test
    void shouldGenerateDifferentHashesForSamePassword() {
        String password = "test-password";

        String firstHash = passwordEncoder.encode(password);
        String secondHash = passwordEncoder.encode(password);

        assertNotEquals(firstHash, secondHash);
    }
}