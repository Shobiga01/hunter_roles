package com.hunter.workspace;

import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface CompanyRepository extends Repository<Company, Integer> {
    Optional<Company> findById(Integer id);

    boolean existsById(Integer id);

    boolean existsByDomainIgnoreCase(String domain);

    Company save(Company company);
}
