package com.hunter.workspace;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface CompanyRepository extends Repository<Company, Integer> {
    Optional<Company> findById(Integer id);

    List<Company> findAll();

    boolean existsById(Integer id);

    boolean existsByDomainIgnoreCase(String domain);

    Company save(Company company);
}
