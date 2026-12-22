package com.pcms.security;

import com.pcms.common.ForbiddenActionException;
import com.pcms.user.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null) {
            throw new ForbiddenActionException("Authenticated user not found");
        }
        return auth.getPrincipal().toString();
    }

    public static Role getCurrentRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getAuthorities() == null) {
            throw new ForbiddenActionException("Authenticated role not found");
        }
        for (GrantedAuthority authority : auth.getAuthorities()) {
            String name = authority.getAuthority();
            if (name != null && name.startsWith("ROLE_")) {
                return Role.valueOf(name.substring(5));
            }
        }
        throw new ForbiddenActionException("Authenticated role not found");
    }

    public static boolean hasRole(Role role) {
        return getCurrentRole() == role;
    }
}
