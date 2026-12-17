package com.hunter.repository;

import com.hunter.entity.UserPermission;
import com.hunter.entity.UserPermissionId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserPermissionRepository extends JpaRepository<UserPermission, UserPermissionId> {

    List<UserPermission> findAllByIdUserId(Integer userId);

    void deleteAllByIdUserId(Integer userId);
}
