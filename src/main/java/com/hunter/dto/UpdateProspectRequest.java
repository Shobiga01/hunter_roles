package com.hunter.dto;

import jakarta.validation.constraints.Min;

public class UpdateProspectRequest {

    private String apolloOrgId;

    private String domain;

    private String name;

    private String website;

    private String industry;

    private String hqCountry;

    @Min(value = 0, message = "employeeCount must be >= 0")
    private Integer employeeCount;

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
}
