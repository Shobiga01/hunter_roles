package com.hunter.auth;

import com.hunter.auth.dto.CurrentUserResponse;
import com.hunter.common.exception.ApiException;
import com.hunter.repository.RolePermissionRepository;
import com.hunter.user.UserAccount;
import com.hunter.user.UserAccountRepository;
import com.hunter.user.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/auth")
public class CurrentUserController {

    private final UserAccountRepository users;
    private final RolePermissionRepository rolePermissions;

    public CurrentUserController(UserAccountRepository users, RolePermissionRepository rolePermissions) {
        this.users = users;
        this.rolePermissions = rolePermissions;
    }

    @GetMapping("/me")
    public CurrentUserResponse getCurrentUser(Authentication authentication) {
        int userId;
        try {
            userId = Integer.parseInt(authentication.getName());
        } catch (NumberFormatException ex) {
            throw ApiException.unauthorized("Invalid authentication token");
        }

        UserAccount user = users.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("User not found"));

        boolean isAdmin = user.getRole() == UserRole.ADMIN;
        List<String> permissions = isAdmin
                ? List.of("*:*")
                : (user.getRoleId() == null
                        ? List.of()
                        : rolePermissions.findPermissionKeysByRoleId(user.getRoleId()));

        return new CurrentUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getCompanyId(),
                user.getRoleId(),
                isAdmin,
                permissions);
    }
}
