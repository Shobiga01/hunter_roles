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
        if (!(authentication instanceof JwtAuthenticationToken jwt) || !jwt.isAuthenticated() || companyId <= 0) {
            return false;
        }

        int userId;
        try {
            userId = Integer.parseInt(jwt.getToken().getSubject());
        } catch (NumberFormatException ex) {
            return false;
        }

        return users.canAccessWorkspace(userId, companyId);
    }
}
