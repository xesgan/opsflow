package org.example.models;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void shouldCreateUserWithValidArguments() {
        User user = new User("testuser", "simulatedHash", UserRole.USER);

        assertNotNull(user.getId());
        assertEquals("testuser", user.getUsername());
        assertEquals("simulatedHash", user.getPasswordHash());
        assertEquals(UserRole.USER, user.getRole());
    }

    @Test
    void shouldRejectBlankUsername() {
        assertThrows(IllegalArgumentException.class,
                () -> new User(" ", "simulatedHash", UserRole.USER));
    }

    @Test
    void shouldRejectBlankPasswordHash() {
        assertThrows(IllegalArgumentException.class,
                () -> new User("testuser", " ", UserRole.USER));
    }

    @Test
    void shouldRejectNullRole() {
        assertThrows(IllegalArgumentException.class,
                () -> new User("testuser", "simulatedHash", null));
    }
}