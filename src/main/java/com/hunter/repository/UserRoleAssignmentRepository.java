package com.hunter.repository;

import com.hunter.entity.UserRoleAssignment;
import com.hunter.entity.UserRoleAssignmentId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserRoleAssignmentRepository extends JpaRepository<UserRoleAssignment, UserRoleAssignmentId> {

    List<UserRoleAssignment> findAllByIdUserId(Integer userId);

    void deleteAllByIdUserId(Integer userId);
}
