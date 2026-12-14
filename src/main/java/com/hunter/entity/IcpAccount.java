package com.hunter.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "icp_accounts")
public class IcpAccount {

    @EmbeddedId
    private IcpAccountId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
        @JoinColumn(name = "company_id", referencedColumnName = "company_id", insertable = false, updatable = false),
        @JoinColumn(name = "account_id", referencedColumnName = "id", insertable = false, updatable = false)
    })
    private Account account;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    public IcpAccountId getId() {
        return id;
    }

    public void setId(IcpAccountId id) {
        this.id = id;
    }

    public Account getAccount() {
        return account;
    }

    public void setAccount(Account account) {
        this.account = account;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
