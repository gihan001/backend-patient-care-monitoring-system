package com.pcms.auth;

import com.pcms.user.Role;

public record LoginResponse(
        String token,
        String tokenType,
        String userId,
        String username,
        String fullName,
        Role role
) {
}