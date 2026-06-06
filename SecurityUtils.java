package com.liveshop.security;

import com.liveshop.entity.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Small helper to pull the authenticated user out of the SecurityContext. */
public final class SecurityUtils {
    private SecurityUtils() {}

    public static AppUserDetails currentUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AppUserDetails details)) {
            throw new IllegalStateException("No authenticated user in context");
        }
        return details;
    }

    public static User currentUser() {
        return currentUserDetails().getUser();
    }

    public static Long currentUserId() {
        return currentUserDetails().getId();
    }
}
