package org.example.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}