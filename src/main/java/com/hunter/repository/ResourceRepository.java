package com.hunter.repository;

import com.hunter.entity.Resource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResourceRepository extends JpaRepository<Resource, Integer> {

    Optional<Resource> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
