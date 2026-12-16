package com.hunter.auth.dto;

import java.util.List;

public record CurrentUserResponse(
        Integer userId,
        String name,
        String email,
        String role,
        Integer companyId,
        Integer roleId,
        boolean admin,
        List<String> permissions) {}
