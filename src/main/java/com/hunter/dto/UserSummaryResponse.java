package com.hunter.dto;

import com.hunter.user.UserAccount;

public class UserSummaryResponse {

    private Integer id;
    private Integer companyId;
    private String name;
    private String email;
    private String role;
    private Integer roleId;

    public static UserSummaryResponse from(UserAccount user, Integer roleId) {
        UserSummaryResponse response = new UserSummaryResponse();
        response.setId(user.getId());
        response.setCompanyId(user.getCompanyId());
        response.setName(user.getName());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole().name());
        response.setRoleId(roleId);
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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getRoleId() {
        return roleId;
    }

    public void setRoleId(Integer roleId) {
        this.roleId = roleId;
    }
}
