package com.hunter.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class AssignUserPermissionsRequest {

    @NotNull(message = "permissions list is required")
    @Valid
    private List<UserPermissionEntry> permissions;

    public List<UserPermissionEntry> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<UserPermissionEntry> permissions) {
        this.permissions = permissions;
    }

    public record UserPermissionEntry(
            @NotNull(message = "resourceId is required") Integer resourceId,
            @NotNull(message = "actionId is required") Integer actionId,
            boolean allowed) {}
}
