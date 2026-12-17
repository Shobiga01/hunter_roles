package com.hunter.auth;

import com.hunter.auth.dto.CurrentUserResponse;
import com.hunter.common.exception.ApiException;
import com.hunter.entity.Role;
import com.hunter.entity.UserPermission;
import com.hunter.entity.UserRoleAssignment;
import com.hunter.repository.RolePermissionRepository;
import com.hunter.repository.RoleRepository;
import com.hunter.repository.UserPermissionRepository;
import com.hunter.repository.UserRoleAssignmentRepository;
import com.hunter.user.UserAccount;
import com.hunter.user.UserAccountRepository;
import com.hunter.user.UserRole;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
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
    private final RoleRepository roleRepository;

    public CurrentUserController(
            UserAccountRepository users,
            RolePermissionRepository rolePermissions,
            UserPermissionRepository userPermissions,
            UserRoleAssignmentRepository userRoleAssignments,
            RoleRepository roleRepository) {
        this.users = users;
        this.rolePermissions = rolePermissions;
        this.userPermissions = userPermissions;
        this.userRoleAssignments = userRoleAssignments;
        this.roleRepository = roleRepository;
    }

    @GetMapping("/me")
    public CurrentUserResponse getCurrentUser(
            Authentication authentication,
            @RequestHeader(value = "X-Active-Role", required = false) Integer requestedRoleId) {
        int userId;
        try {
            userId = Integer.parseInt(authentication.getName());
        } catch (NumberFormatException ex) {
            throw ApiException.unauthorized("Invalid authentication token");
        }

        UserAccount user = users.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("User not found"));

        boolean isAdmin = user.getRole() == UserRole.ADMIN;
        if (isAdmin) {
            return new CurrentUserResponse(
                    user.getId(),
                    user.getName(),
                    user.getEmail(),
                    user.getRole().name(),
                    user.getCompanyId(),
                    1,
                    "ADMIN",
                    List.of(new CurrentUserResponse.RoleOption(1, "ADMIN")),
                    true,
                    List.of("*:*"));
        }

        List<Integer> assignedIds = userRoleAssignments.findAllByIdUserId(user.getId()).stream()
                .map(link -> link.getId().getRoleId())
                .toList();
        List<Role> assignedRoles = assignedIds.isEmpty()
                ? List.of()
                : roleRepository.findAllById(assignedIds);

        Role activeRole = null;
        if (requestedRoleId != null) {
            activeRole = assignedRoles.stream()
                    .filter(r -> r.getId().equals(requestedRoleId))
                    .findFirst()
                    .orElseThrow(() -> new AccessDeniedException("Role not assigned to user"));
        } else if (!assignedRoles.isEmpty()) {
            activeRole = assignedRoles.get(0);
        }

        Set<String> effective = new LinkedHashSet<>();
        if (activeRole != null) {
            effective.addAll(rolePermissions.findPermissionKeysByRoleId(activeRole.getId()));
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

        List<CurrentUserResponse.RoleOption> roleOptions = assignedRoles.stream()
                .map(r -> new CurrentUserResponse.RoleOption(r.getId(), r.getName()))
                .toList();

        return new CurrentUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getCompanyId(),
                activeRole != null ? activeRole.getId() : null,
                activeRole != null ? activeRole.getName() : user.getRole().name(),
                roleOptions,
                false,
                List.copyOf(effective));
    }
}
