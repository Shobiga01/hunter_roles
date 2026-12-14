package com.hunter.auth.dto;

public record AdminRegistrationRequest(
        String name,
        String email,
        String password) {}
