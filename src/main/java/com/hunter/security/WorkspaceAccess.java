package com.hunter.security;

import com.hunter.user.UserAccountRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component("workspaceAccess")
public class WorkspaceAccess {
    private final UserAccountRepository users;

    public WorkspaceAccess(UserAccountRepository users) {
        this.users = users;
    }

    public boolean canAccess(Authentication authentication, int companyId) {
        Integer userId = extractUserId(authentication);
        if (userId == null || companyId <= 0) {
            return false;
        }
        return users.canAccessWorkspace(userId, companyId);
    }

    public boolean isAdmin(Authentication authentication) {
        Integer userId = extractUserId(authentication);
        return userId != null && users.isAdmin(userId);
    }

    private Integer extractUserId(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken jwt) || !jwt.isAuthenticated()) {
            return null;
        }
        try {
            return Integer.parseInt(jwt.getToken().getSubject());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
