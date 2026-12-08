package com.incicop.incident.security;

import com.incicop.incident.entity.Role;

public record AuthenticatedUser(
        Long userId,
        String email,
        String fullName,
        Role role
) {
}
