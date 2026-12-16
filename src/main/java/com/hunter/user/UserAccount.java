package com.hunter.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class UserAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "company_id")
    private Integer companyId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Column(name = "role_id")
    private Integer roleId;

    @Column(name = "password_hash", columnDefinition = "text")
    private String passwordHash;

    protected UserAccount() {}

    public static UserAccount workspaceUser(Integer companyId, String name, String email, String passwordHash) {
        UserAccount user = new UserAccount();
        user.companyId = companyId;
        user.name = name;
        user.email = email;
        user.role = UserRole.USER;
        user.roleId = 2;
        user.passwordHash = passwordHash;
        return user;
    }

    public static UserAccount admin(String name, String email, String passwordHash) {
        UserAccount user = new UserAccount();
        user.companyId = null;
        user.name = name;
        user.email = email;
        user.role = UserRole.ADMIN;
        user.passwordHash = passwordHash;
        return user;
    }

    public Integer getId() {
        return id;
    }

    public Integer getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    public Integer getRoleId() {
        return roleId;
    }

    public void setRoleId(Integer roleId) {
        this.roleId = roleId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
