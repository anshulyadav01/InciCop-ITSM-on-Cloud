package com.incicop.notification.security;

public record AuthenticatedUser(
        Long userId,
        String email,
        String fullName,
        String role
) {
}
