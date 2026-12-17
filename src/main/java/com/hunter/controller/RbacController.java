package com.hunter.controller;

import com.hunter.dto.AssignPermissionsRequest;
import com.hunter.dto.AssignUserPermissionsRequest;
import com.hunter.dto.AssignUserRoleRequest;
import com.hunter.dto.CreateRoleRequest;
import com.hunter.dto.NameRequest;
import com.hunter.dto.RoleResponse;
import com.hunter.dto.UserSummaryResponse;
import com.hunter.entity.Action;
import com.hunter.entity.Resource;
import com.hunter.service.RbacService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/rbac")
@PreAuthorize("@workspaceAccess.isAdmin(authentication)")
public class RbacController {

    private final RbacService rbacService;

    public RbacController(RbacService rbacService) {
        this.rbacService = rbacService;
    }

    @GetMapping("/resources")
    public ResponseEntity<List<Resource>> getResources() {
        return ResponseEntity.ok(rbacService.getAllResources());
    }

    @PostMapping("/resources")
    public ResponseEntity<Resource> createResource(@Valid @RequestBody NameRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rbacService.createResource(request.getName()));
    }

    @DeleteMapping("/resources/{resourceId}")
    public ResponseEntity<Void> deleteResource(@PathVariable Integer resourceId) {
        rbacService.deleteResource(resourceId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/actions")
    public ResponseEntity<List<Action>> getActions() {
        return ResponseEntity.ok(rbacService.getAllActions());
    }

    @PostMapping("/actions")
    public ResponseEntity<Action> createAction(@Valid @RequestBody NameRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rbacService.createAction(request.getName()));
    }

    @DeleteMapping("/actions/{actionId}")
    public ResponseEntity<Void> deleteAction(@PathVariable Integer actionId) {
        rbacService.deleteAction(actionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/roles")
    public ResponseEntity<List<RoleResponse>> getRoles() {
        return ResponseEntity.ok(rbacService.getAllRoles());
    }

    @PostMapping("/roles")
    public ResponseEntity<RoleResponse> createRole(@Valid @RequestBody CreateRoleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rbacService.createRole(request));
    }

    @DeleteMapping("/roles/{roleId}")
    public ResponseEntity<Void> deleteRole(@PathVariable Integer roleId) {
        rbacService.deleteRole(roleId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/roles/{roleId}/permissions")
    public ResponseEntity<RoleResponse> assignPermissions(
            @PathVariable Integer roleId,
            @Valid @RequestBody AssignPermissionsRequest request) {
        return ResponseEntity.ok(rbacService.assignPermissions(roleId, request));
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserSummaryResponse>> getUsers() {
        return ResponseEntity.ok(rbacService.getAllUsers());
    }

    @PatchMapping("/users/{userId}/role")
    public ResponseEntity<UserSummaryResponse> assignUserRole(
            @PathVariable Integer userId,
            @Valid @RequestBody AssignUserRoleRequest request) {
        return ResponseEntity.ok(rbacService.assignUserRoles(userId, request.getRoleIds()));
    }

    @GetMapping("/users/{userId}/permissions")
    public ResponseEntity<List<String>> getUserPermissions(@PathVariable Integer userId) {
        return ResponseEntity.ok(rbacService.getUserEffectivePermissions(userId));
    }

    @PutMapping("/users/{userId}/permissions")
    public ResponseEntity<List<String>> assignUserPermissions(
            @PathVariable Integer userId,
            @Valid @RequestBody AssignUserPermissionsRequest request) {
        return ResponseEntity.ok(rbacService.assignUserPermissions(userId, request));
    }
}
