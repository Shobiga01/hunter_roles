package com.hunter.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "user_roles")
public class UserRoleAssignment {

    @EmbeddedId
    private UserRoleAssignmentId id;

    public UserRoleAssignment() {}

    public UserRoleAssignment(UserRoleAssignmentId id) {
        this.id = id;
    }

    public UserRoleAssignmentId getId() {
        return id;
    }

    public void setId(UserRoleAssignmentId id) {
        this.id = id;
    }
}
