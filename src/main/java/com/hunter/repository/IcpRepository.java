package com.hunter.repository;

import com.hunter.entity.Icp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IcpRepository extends JpaRepository<Icp, Integer> {

    List<Icp> findAllByCompanyId(Integer companyId);

    Optional<Icp> findByIdAndCompanyId(Integer id, Integer companyId);

    boolean existsByIdAndCompanyId(Integer id, Integer companyId);
}
