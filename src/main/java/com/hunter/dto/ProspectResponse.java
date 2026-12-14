package com.hunter.dto;

import com.hunter.entity.Account;
import java.time.Instant;

public class ProspectResponse {

    private Integer id;
    private Integer companyId;
    private String apolloOrgId;
    private String domain;
    private String name;
    private String website;
    private String industry;
    private String hqCountry;
    private Integer employeeCount;
    private Instant createdAt;

    public static ProspectResponse from(Account account) {
        ProspectResponse response = new ProspectResponse();
        response.setId(account.getId());
        response.setCompanyId(account.getCompanyId());
        response.setApolloOrgId(account.getApolloOrgId());
        response.setDomain(account.getDomain());
        response.setName(account.getName());
        response.setWebsite(account.getWebsite());
        response.setIndustry(account.getIndustry());
        response.setHqCountry(account.getHqCountry());
        response.setEmployeeCount(account.getEmployeeCount());
        response.setCreatedAt(account.getCreatedAt());
        return response;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getCompanyId() {
        return companyId;
    }

    public void setCompanyId(Integer companyId) {
        this.companyId = companyId;
    }

    public String getApolloOrgId() {
        return apolloOrgId;
    }

    public void setApolloOrgId(String apolloOrgId) {
        this.apolloOrgId = apolloOrgId;
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public String getHqCountry() {
        return hqCountry;
    }

    public void setHqCountry(String hqCountry) {
        this.hqCountry = hqCountry;
    }

    public Integer getEmployeeCount() {
        return employeeCount;
    }

    public void setEmployeeCount(Integer employeeCount) {
        this.employeeCount = employeeCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
