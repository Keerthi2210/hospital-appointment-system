package com.hams.dto.response;

public record CurrentUserResponse(Long userId, String email, String role) {
}