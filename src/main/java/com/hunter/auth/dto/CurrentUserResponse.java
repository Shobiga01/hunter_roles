package com.hunter.auth.dto;

import java.util.List;

public record CurrentUserResponse(
        Integer userId,
        String name,
        String email,
        String role,
        Integer companyId,
        Integer activeRoleId,
        String activeRoleName,
        List<RoleOption> roles,
        boolean admin,
        List<String> permissions) {

    public record RoleOption(Integer id, String name) {}
}
