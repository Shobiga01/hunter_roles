package com.hunter.auth.dto;

public record AdminRegistrationResponse(
        int userId,
        String accessToken,
        String tokenType,
        long expiresIn) {}
