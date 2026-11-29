package com.hams.dto.response;

import com.hams.entity.Role;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        Long userId,
        String email,
        Role role
) {
}