package com.hunter.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class IcpAccountId implements Serializable {

    @Column(name = "company_id")
    private Integer companyId;

    @Column(name = "icp_id")
    private Integer icpId;

    @Column(name = "account_id")
    private Integer accountId;

    public IcpAccountId() {}

    public IcpAccountId(Integer companyId, Integer icpId, Integer accountId) {
        this.companyId = companyId;
        this.icpId = icpId;
        this.accountId = accountId;
    }

    public Integer getCompanyId() {
        return companyId;
    }

    public void setCompanyId(Integer companyId) {
        this.companyId = companyId;
    }

    public Integer getIcpId() {
        return icpId;
    }

    public void setIcpId(Integer icpId) {
        this.icpId = icpId;
    }

    public Integer getAccountId() {
        return accountId;
    }

    public void setAccountId(Integer accountId) {
        this.accountId = accountId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IcpAccountId that)) return false;
        return Objects.equals(companyId, that.companyId)
                && Objects.equals(icpId, that.icpId)
                && Objects.equals(accountId, that.accountId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(companyId, icpId, accountId);
    }
}
