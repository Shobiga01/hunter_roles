package com.hunter.repository;

import com.hunter.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Integer> {

    Optional<Account> findByIdAndCompanyId(Integer id, Integer companyId);

    boolean existsByCompanyIdAndDomain(Integer companyId, String domain);

    boolean existsByCompanyIdAndApolloOrgId(Integer companyId, String apolloOrgId);
}
