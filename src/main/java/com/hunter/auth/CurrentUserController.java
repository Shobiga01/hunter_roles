package com.hunter.auth;

import com.hunter.auth.dto.CurrentUserResponse;
import com.hunter.common.exception.ApiException;
import com.hunter.entity.UserPermission;
import com.hunter.entity.UserRoleAssignment;
import com.hunter.repository.RolePermissionRepository;
import com.hunter.repository.UserPermissionRepository;
import com.hunter.repository.UserRoleAssignmentRepository;
import com.hunter.user.UserAccount;
import com.hunter.user.UserAccountRepository;
import com.hunter.user.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/auth")
public class CurrentUserController {

    private final UserAccountRepository users;
    private final RolePermissionRepository rolePermissions;
    private final UserPermissionRepository userPermissions;
    private final UserRoleAssignmentRepository userRoleAssignments;

    public CurrentUserController(
            UserAccountRepository users,
            RolePermissionRepository rolePermissions,
            UserPermissionRepository userPermissions,
            UserRoleAssignmentRepository userRoleAssignments) {
        this.users = users;
        this.rolePermissions = rolePermissions;
        this.userPermissions = userPermissions;
        this.userRoleAssignments = userRoleAssignments;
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
        List<UserRoleAssignment> roleLinks = isAdmin
                ? List.of()
                : userRoleAssignments.findAllByIdUserId(user.getId());
        Integer primaryRoleId = roleLinks.isEmpty() ? null : roleLinks.get(0).getId().getRoleId();

        List<String> permissions;
        if (isAdmin) {
            permissions = List.of("*:*");
        } else {
            Set<String> effective = new LinkedHashSet<>();
            for (UserRoleAssignment link : roleLinks) {
                effective.addAll(rolePermissions.findPermissionKeysByRoleId(link.getId().getRoleId()));
            }
            for (UserPermission up : userPermissions.findAllByIdUserId(user.getId())) {
                String key = up.getResource().getName().toUpperCase(Locale.ROOT)
                        + ":" + up.getAction().getName().toUpperCase(Locale.ROOT);
                if (up.isAllowed()) {
                    effective.add(key);
                } else {
                    effective.remove(key);
                }
            }
            permissions = List.copyOf(effective);
        }

        return new CurrentUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getCompanyId(),
                primaryRoleId,
                isAdmin,
                permissions);
    }
}
