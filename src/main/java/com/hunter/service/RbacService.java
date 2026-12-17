package com.hunter.service;

import com.hunter.dto.AssignPermissionsRequest;
import com.hunter.dto.AssignUserPermissionsRequest;
import com.hunter.dto.CreateRoleRequest;
import com.hunter.dto.RoleResponse;
import com.hunter.dto.UserSummaryResponse;
import com.hunter.entity.Action;
import com.hunter.entity.Resource;
import com.hunter.entity.Role;
import com.hunter.entity.RolePermission;
import com.hunter.entity.RolePermissionId;
import com.hunter.entity.UserPermission;
import com.hunter.entity.UserPermissionId;
import com.hunter.entity.UserRoleAssignment;
import com.hunter.entity.UserRoleAssignmentId;
import com.hunter.exception.BadRequestException;
import com.hunter.exception.ResourceNotFoundException;
import com.hunter.repository.ActionRepository;
import com.hunter.repository.ResourceRepository;
import com.hunter.repository.RolePermissionRepository;
import com.hunter.repository.RoleRepository;
import com.hunter.repository.UserPermissionRepository;
import com.hunter.repository.UserRoleAssignmentRepository;
import com.hunter.user.UserAccount;
import com.hunter.user.UserAccountRepository;
import com.hunter.user.UserRole;
import com.hunter.workspace.CompanyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class RbacService {

    private final ResourceRepository resourceRepository;
    private final ActionRepository actionRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserPermissionRepository userPermissionRepository;
    private final UserRoleAssignmentRepository userRoleAssignmentRepository;
    private final UserAccountRepository userAccountRepository;
    private final CompanyRepository companyRepository;

    public RbacService(
            ResourceRepository resourceRepository,
            ActionRepository actionRepository,
            RoleRepository roleRepository,
            RolePermissionRepository rolePermissionRepository,
            UserPermissionRepository userPermissionRepository,
            UserRoleAssignmentRepository userRoleAssignmentRepository,
            UserAccountRepository userAccountRepository,
            CompanyRepository companyRepository) {
        this.resourceRepository = resourceRepository;
        this.actionRepository = actionRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.userPermissionRepository = userPermissionRepository;
        this.userRoleAssignmentRepository = userRoleAssignmentRepository;
        this.userAccountRepository = userAccountRepository;
        this.companyRepository = companyRepository;
    }

    @Transactional(readOnly = true)
    public List<Resource> getAllResources() {
        return resourceRepository.findAll();
    }

    @Transactional
    public Resource createResource(String rawName) {
        String name = normalizeName(rawName, "Resource");
        if (resourceRepository.existsByNameIgnoreCase(name)) {
            throw new BadRequestException("Resource already exists: " + name);
        }
        Resource resource = new Resource();
        resource.setName(name);
        return resourceRepository.save(resource);
    }

    @Transactional
    public void deleteResource(Integer resourceId) {
        if (!resourceRepository.existsById(resourceId)) {
            throw new ResourceNotFoundException("Resource not found: " + resourceId);
        }
        resourceRepository.deleteById(resourceId);
    }

    @Transactional(readOnly = true)
    public List<Action> getAllActions() {
        return actionRepository.findAll();
    }

    @Transactional
    public Action createAction(String rawName) {
        String name = normalizeName(rawName, "Action");
        if (actionRepository.existsByNameIgnoreCase(name)) {
            throw new BadRequestException("Action already exists: " + name);
        }
        Action action = new Action();
        action.setName(name);
        return actionRepository.save(action);
    }

    @Transactional
    public void deleteAction(Integer actionId) {
        if (!actionRepository.existsById(actionId)) {
            throw new ResourceNotFoundException("Action not found: " + actionId);
        }
        actionRepository.deleteById(actionId);
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> getAllRoles() {
        return roleRepository.findAll().stream()
                .map(role -> RoleResponse.from(
                        role,
                        rolePermissionRepository.findPermissionKeysByRoleId(role.getId())))
                .toList();
    }

    @Transactional
    public RoleResponse createRole(CreateRoleRequest request) {
        String name = normalizeName(request.getName(), "Role");
        Integer companyId = request.getCompanyId();

        if (companyId != null) {
            if (!companyRepository.existsById(companyId)) {
                throw new ResourceNotFoundException("Workspace not found: " + companyId);
            }
            if (roleRepository.existsByCompanyIdAndNameIgnoreCase(companyId, name)) {
                throw new BadRequestException("Role already exists in workspace: " + name);
            }
        } else if (roleRepository.existsByCompanyIdIsNullAndNameIgnoreCase(name)) {
            throw new BadRequestException("Global role already exists: " + name);
        }

        Role role = new Role();
        role.setCompanyId(companyId);
        role.setName(name);
        role.setGlobalAdmin(false);

        Role saved = roleRepository.save(role);
        return RoleResponse.from(saved, List.of());
    }

    @Transactional
    public void deleteRole(Integer roleId) {
        Role role = findRole(roleId);
        if (role.isGlobalAdmin() || Integer.valueOf(2).equals(role.getId())) {
            throw new BadRequestException("Default system roles cannot be deleted");
        }
        roleRepository.delete(role);
    }

    @Transactional
    public RoleResponse assignPermissions(Integer roleId, AssignPermissionsRequest request) {
        Role role = findRole(roleId);
        if (role.isGlobalAdmin()) {
            throw new BadRequestException("Global ADMIN role already has all permissions");
        }

        rolePermissionRepository.deleteAllByIdRoleId(roleId);
        rolePermissionRepository.flush();

        for (AssignPermissionsRequest.PermissionEntry entry : request.getPermissions()) {
            if (!resourceRepository.existsById(entry.resourceId())) {
                throw new ResourceNotFoundException("Resource not found: " + entry.resourceId());
            }
            if (!actionRepository.existsById(entry.actionId())) {
                throw new ResourceNotFoundException("Action not found: " + entry.actionId());
            }
            rolePermissionRepository.save(
                    new RolePermission(new RolePermissionId(roleId, entry.resourceId(), entry.actionId())));
        }

        return RoleResponse.from(role, rolePermissionRepository.findPermissionKeysByRoleId(roleId));
    }

    @Transactional(readOnly = true)
    public List<UserSummaryResponse> getAllUsers() {
        return userAccountRepository.findAll().stream()
                .map(user -> {
                    List<Integer> roleIds = userRoleAssignmentRepository.findAllByIdUserId(user.getId())
                            .stream()
                            .map(link -> link.getId().getRoleId())
                            .toList();
                    return UserSummaryResponse.from(user, roleIds);
                })
                .toList();
    }

    @Transactional
    public UserSummaryResponse assignUserRoles(Integer userId, List<Integer> roleIds) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        if (user.getRole() == UserRole.ADMIN) {
            throw new BadRequestException("Cannot reassign role for global ADMIN user");
        }
        List<Integer> distinctIds = roleIds.stream().distinct().toList();
        for (Integer roleId : distinctIds) {
            Role role = findRole(roleId);
            if (role.isGlobalAdmin()) {
                throw new BadRequestException("Cannot assign global ADMIN role to a workspace user");
            }
            if (role.getCompanyId() != null && !role.getCompanyId().equals(user.getCompanyId())) {
                throw new BadRequestException("Role belongs to a different workspace");
            }
        }
        userRoleAssignmentRepository.deleteAllByIdUserId(userId);
        userRoleAssignmentRepository.flush();
        for (Integer roleId : distinctIds) {
            userRoleAssignmentRepository.save(new UserRoleAssignment(new UserRoleAssignmentId(userId, roleId)));
        }
        return UserSummaryResponse.from(user, distinctIds);
    }

    @Transactional(readOnly = true)
    public List<String> getUserEffectivePermissions(Integer userId) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        if (user.getRole() == UserRole.ADMIN) {
            return List.of("*:*");
        }
        Set<String> effective = new LinkedHashSet<>();
        for (UserRoleAssignment link : userRoleAssignmentRepository.findAllByIdUserId(userId)) {
            effective.addAll(rolePermissionRepository.findPermissionKeysByRoleId(link.getId().getRoleId()));
        }
        for (UserPermission up : userPermissionRepository.findAllByIdUserId(userId)) {
            String key = up.getResource().getName().toUpperCase(Locale.ROOT)
                    + ":" + up.getAction().getName().toUpperCase(Locale.ROOT);
            if (up.isAllowed()) {
                effective.add(key);
            } else {
                effective.remove(key);
            }
        }
        return List.copyOf(effective);
    }

    @Transactional
    public List<String> assignUserPermissions(Integer userId, AssignUserPermissionsRequest request) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        if (user.getRole() == UserRole.ADMIN) {
            throw new BadRequestException("Global ADMIN already has all permissions");
        }

        userPermissionRepository.deleteAllByIdUserId(userId);
        userPermissionRepository.flush();

        for (AssignUserPermissionsRequest.UserPermissionEntry entry : request.getPermissions()) {
            if (!resourceRepository.existsById(entry.resourceId())) {
                throw new ResourceNotFoundException("Resource not found: " + entry.resourceId());
            }
            if (!actionRepository.existsById(entry.actionId())) {
                throw new ResourceNotFoundException("Action not found: " + entry.actionId());
            }
            userPermissionRepository.save(new UserPermission(
                    new UserPermissionId(userId, entry.resourceId(), entry.actionId()),
                    entry.allowed()));
        }
        userPermissionRepository.flush();

        return getUserEffectivePermissions(userId);
    }

    private Role findRole(Integer roleId) {
        return roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleId));
    }

    private String normalizeName(String rawName, String label) {
        if (rawName == null || rawName.isBlank()) {
            throw new BadRequestException(label + " name cannot be blank");
        }
        return rawName.trim().toUpperCase(Locale.ROOT);
    }
}
