package com.hunter.repository;

import com.hunter.entity.RolePermission;
import com.hunter.entity.RolePermissionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {

    @Query("""
            SELECT CONCAT(UPPER(rp.resource.name), ':', UPPER(rp.action.name))
            FROM RolePermission rp
            WHERE rp.id.roleId = :roleId
            """)
    List<String> findPermissionKeysByRoleId(@Param("roleId") Integer roleId);

    void deleteAllByIdRoleId(Integer roleId);
}
