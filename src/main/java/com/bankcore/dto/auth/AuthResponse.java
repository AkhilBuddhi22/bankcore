package com.bankcore.dto.auth;

public record AuthResponse(

    String accessToken,
    String tokenType,
    long expiresIn,
    Long userId,
    String fullName,
    String email,
    String role

) {}
