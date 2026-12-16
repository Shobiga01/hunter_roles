package com.hunter.repository;

import com.hunter.entity.Action;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ActionRepository extends JpaRepository<Action, Integer> {

    Optional<Action> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
