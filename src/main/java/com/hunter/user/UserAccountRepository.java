package com.hunter.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface UserAccountRepository extends Repository<UserAccount, Integer> {
    UserAccount save(UserAccount user);

    Optional<UserAccount> findById(Integer id);

    List<UserAccount> findAll();

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            SELECT u FROM UserAccount u
            WHERE LOWER(u.email) = LOWER(:email) AND u.passwordHash IS NOT NULL
            """)
    Optional<UserAccount> findWithCredentials(@Param("email") String email);

    @Query("""
            SELECT COUNT(u) > 0 FROM UserAccount u
            WHERE u.id = :userId
              AND (u.role = com.hunter.user.UserRole.ADMIN
                   OR (u.role = com.hunter.user.UserRole.USER AND u.companyId = :companyId))
            """)
    boolean canAccessWorkspace(@Param("userId") int userId, @Param("companyId") int companyId);

    @Query("""
            SELECT COUNT(u) > 0 FROM UserAccount u
            WHERE u.id = :userId
              AND u.role = com.hunter.user.UserRole.ADMIN
            """)
    boolean isAdmin(@Param("userId") int userId);

    @Query("""
            SELECT COUNT(u) > 0 FROM UserAccount u
            WHERE u.id = :userId
              AND (
                u.role = com.hunter.user.UserRole.ADMIN
                OR (
                  u.role = com.hunter.user.UserRole.USER
                  AND u.companyId = :companyId
                  AND (
                    EXISTS (
                      SELECT 1 FROM com.hunter.entity.UserPermission up
                      WHERE up.id.userId = u.id
                        AND UPPER(up.resource.name) = UPPER(:resource)
                        AND UPPER(up.action.name) = UPPER(:action)
                        AND up.allowed = true
                    )
                    OR (
                      NOT EXISTS (
                        SELECT 1 FROM com.hunter.entity.UserPermission up
                        WHERE up.id.userId = u.id
                          AND UPPER(up.resource.name) = UPPER(:resource)
                          AND UPPER(up.action.name) = UPPER(:action)
                      )
                      AND EXISTS (
                        SELECT 1 FROM com.hunter.entity.UserRoleAssignment ura, com.hunter.entity.RolePermission rp
                        WHERE ura.id.userId = u.id
                          AND rp.id.roleId = ura.id.roleId
                          AND UPPER(rp.resource.name) = UPPER(:resource)
                          AND UPPER(rp.action.name) = UPPER(:action)
                      )
                    )
                  )
                )
              )
            """)
    boolean hasPermission(
            @Param("userId") int userId,
            @Param("companyId") int companyId,
            @Param("resource") String resource,
            @Param("action") String action);

    @Query("""
            SELECT COUNT(u) > 0 FROM UserAccount u
            WHERE u.id = :userId
              AND (
                u.role = com.hunter.user.UserRole.ADMIN
                OR (
                  u.role = com.hunter.user.UserRole.USER
                  AND u.companyId = :companyId
                  AND EXISTS (
                    SELECT 1 FROM com.hunter.entity.UserRoleAssignment ura
                    WHERE ura.id.userId = u.id AND ura.id.roleId = :roleId
                  )
                  AND (
                    EXISTS (
                      SELECT 1 FROM com.hunter.entity.UserPermission up
                      WHERE up.id.userId = u.id
                        AND UPPER(up.resource.name) = UPPER(:resource)
                        AND UPPER(up.action.name) = UPPER(:action)
                        AND up.allowed = true
                    )
                    OR (
                      NOT EXISTS (
                        SELECT 1 FROM com.hunter.entity.UserPermission up
                        WHERE up.id.userId = u.id
                          AND UPPER(up.resource.name) = UPPER(:resource)
                          AND UPPER(up.action.name) = UPPER(:action)
                      )
                      AND EXISTS (
                        SELECT 1 FROM com.hunter.entity.RolePermission rp
                        WHERE rp.id.roleId = :roleId
                          AND UPPER(rp.resource.name) = UPPER(:resource)
                          AND UPPER(rp.action.name) = UPPER(:action)
                      )
                    )
                  )
                )
              )
            """)
    boolean hasPermissionForRole(
            @Param("userId") int userId,
            @Param("companyId") int companyId,
            @Param("roleId") int roleId,
            @Param("resource") String resource,
            @Param("action") String action);

    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO users (company_id, name, email, role, password_hash)
            VALUES (:companyId, :name, :email, :role, :hash)
            ON DUPLICATE KEY UPDATE
                password_hash = IF(
                    users.role = VALUES(role) AND users.company_id <=> VALUES(company_id),
                    COALESCE(users.password_hash, VALUES(password_hash)),
                    users.password_hash
                )
            """, nativeQuery = true)
    int provision(@Param("companyId") Integer companyId, @Param("name") String name,
            @Param("email") String email, @Param("role") String role, @Param("hash") String hash);
}
