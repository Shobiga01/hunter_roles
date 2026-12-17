package com.hunter.dto;

import com.hunter.user.UserAccount;
import java.util.List;

public class UserSummaryResponse {

    private Integer id;
    private Integer companyId;
    private String name;
    private String email;
    private String role;
    private List<Integer> roleIds;

    public static UserSummaryResponse from(UserAccount user, List<Integer> roleIds) {
        UserSummaryResponse response = new UserSummaryResponse();
        response.setId(user.getId());
        response.setCompanyId(user.getCompanyId());
        response.setName(user.getName());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole().name());
        response.setRoleIds(roleIds);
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

    public List<Integer> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Integer> roleIds) {
        this.roleIds = roleIds;
    }
}
