package com.hunter.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class AssignPermissionsRequest {

    @NotNull(message = "permissions list is required")
    @Valid
    private List<PermissionEntry> permissions;

    public List<PermissionEntry> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<PermissionEntry> permissions) {
        this.permissions = permissions;
    }

    public record PermissionEntry(
            @NotNull(message = "resourceId is required") Integer resourceId,
            @NotNull(message = "actionId is required") Integer actionId) {}
}
