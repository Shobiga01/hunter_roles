package com.hunter.repository;

import com.hunter.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoleRepository extends JpaRepository<Role, Integer> {

    List<Role> findAllByCompanyIdOrCompanyIdIsNull(Integer companyId);

    boolean existsByCompanyIdAndNameIgnoreCase(Integer companyId, String name);

    boolean existsByCompanyIdIsNullAndNameIgnoreCase(String name);
}
