package com.hunter.dto;

import jakarta.validation.constraints.NotNull;

public class AssignUserRoleRequest {

    @NotNull(message = "roleId is required")
    private Integer roleId;

    public Integer getRoleId() {
        return roleId;
    }

    public void setRoleId(Integer roleId) {
        this.roleId = roleId;
    }
}
