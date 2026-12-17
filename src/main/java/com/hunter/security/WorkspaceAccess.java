package com.hunter.security;

import com.hunter.user.UserAccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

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

    public boolean hasPermission(Authentication authentication, int companyId, String resource, String action) {
        Integer userId = extractUserId(authentication);
        if (userId == null || companyId <= 0 || resource == null || action == null) {
            return false;
        }
        Integer activeRoleId = extractActiveRoleId();
        if (activeRoleId != null) {
            return users.hasPermissionForRole(userId, companyId, activeRoleId, resource, action);
        }
        return users.hasPermission(userId, companyId, resource, action);
    }

    private Integer extractActiveRoleId() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            String raw = req.getHeader("X-Active-Role");
            if (raw != null && !raw.isBlank()) {
                try {
                    return Integer.parseInt(raw.strip());
                } catch (NumberFormatException ignored) {
                    return -1;
                }
            }
        }
        return null;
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
