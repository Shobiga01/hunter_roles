package com.hunter.dto;

import com.hunter.entity.Role;
import java.util.List;

public class RoleResponse {

    private Integer id;
    private Integer companyId;
    private String name;
    private boolean globalAdmin;
    private List<String> permissions;

    public static RoleResponse from(Role role, List<String> permissions) {
        RoleResponse response = new RoleResponse();
        response.setId(role.getId());
        response.setCompanyId(role.getCompanyId());
        response.setName(role.getName());
        response.setGlobalAdmin(role.isGlobalAdmin());
        response.setPermissions(permissions);
        return response;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getCompanyId() {
        return companyId;
    }

    public void setCompanyId(Integer companyId) {
        this.companyId = companyId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isGlobalAdmin() {
        return globalAdmin;
    }

    public void setGlobalAdmin(boolean globalAdmin) {
        this.globalAdmin = globalAdmin;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<String> permissions) {
        this.permissions = permissions;
    }
}
