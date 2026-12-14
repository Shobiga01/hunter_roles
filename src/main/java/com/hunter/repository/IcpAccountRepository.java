package com.hunter.repository;

import com.hunter.entity.Account;
import com.hunter.entity.IcpAccount;
import com.hunter.entity.IcpAccountId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IcpAccountRepository extends JpaRepository<IcpAccount, IcpAccountId> {

    @Query("SELECT ia.account FROM IcpAccount ia WHERE ia.id.companyId = :companyId AND ia.id.icpId = :icpId")
    List<Account> findProspectsByCompanyIdAndIcpId(
            @Param("companyId") Integer companyId,
            @Param("icpId") Integer icpId
    );
}
