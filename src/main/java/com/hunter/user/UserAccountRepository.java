package com.hunter.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface UserAccountRepository extends Repository<UserAccount, Integer> {
    UserAccount save(UserAccount user);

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

    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO users (company_id, name, email, role, password_hash)
            VALUES (:companyId, :name, :email, :role, :hash)
            ON CONFLICT (LOWER(email)) DO UPDATE
            SET password_hash = COALESCE(users.password_hash, EXCLUDED.password_hash)
            WHERE users.role = EXCLUDED.role
              AND users.company_id IS NOT DISTINCT FROM EXCLUDED.company_id
            """, nativeQuery = true)
    int provision(@Param("companyId") Integer companyId, @Param("name") String name,
            @Param("email") String email, @Param("role") String role, @Param("hash") String hash);
}
