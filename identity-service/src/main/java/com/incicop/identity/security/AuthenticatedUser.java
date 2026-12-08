package com.incicop.identity.security;

import com.incicop.identity.entity.Role;

public record AuthenticatedUser(
        Long userId,
        String email,
        String fullName,
        Role role
) {
}
