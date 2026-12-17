package com.hunter.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class UserPermissionId implements Serializable {

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "resource_id")
    private Integer resourceId;

    @Column(name = "action_id")
    private Integer actionId;

    public UserPermissionId() {}

    public UserPermissionId(Integer userId, Integer resourceId, Integer actionId) {
        this.userId = userId;
        this.resourceId = resourceId;
        this.actionId = actionId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getResourceId() {
        return resourceId;
    }

    public void setResourceId(Integer resourceId) {
        this.resourceId = resourceId;
    }

    public Integer getActionId() {
        return actionId;
    }

    public void setActionId(Integer actionId) {
        this.actionId = actionId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserPermissionId that)) return false;
        return Objects.equals(userId, that.userId)
                && Objects.equals(resourceId, that.resourceId)
                && Objects.equals(actionId, that.actionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, resourceId, actionId);
    }
}
