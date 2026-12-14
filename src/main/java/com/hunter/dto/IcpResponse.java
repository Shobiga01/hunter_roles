package com.hunter.dto;

import com.hunter.entity.Icp;
import java.time.Instant;
import java.util.List;

public class IcpResponse {

    private Integer id;
    private Integer companyId;
    private String name;
    private String description;
    private List<String> industries;
    private List<String> hqCountries;
    private Integer minSize;
    private Integer maxSize;
    private Instant createdAt;
    private Instant updatedAt;

    public static IcpResponse from(Icp icp) {
        IcpResponse response = new IcpResponse();
        response.setId(icp.getId());
        response.setCompanyId(icp.getCompanyId());
        response.setName(icp.getName());
        response.setDescription(icp.getDescription());
        response.setIndustries(icp.getIndustries());
        response.setHqCountries(icp.getHqCountries());
        response.setMinSize(icp.getMinSize());
        response.setMaxSize(icp.getMaxSize());
        response.setCreatedAt(icp.getCreatedAt());
        response.setUpdatedAt(icp.getUpdatedAt());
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getIndustries() {
        return industries;
    }

    public void setIndustries(List<String> industries) {
        this.industries = industries;
    }

    public List<String> getHqCountries() {
        return hqCountries;
    }

    public void setHqCountries(List<String> hqCountries) {
        this.hqCountries = hqCountries;
    }

    public Integer getMinSize() {
        return minSize;
    }

    public void setMinSize(Integer minSize) {
        this.minSize = minSize;
    }

    public Integer getMaxSize() {
        return maxSize;
    }

    public void setMaxSize(Integer maxSize) {
        this.maxSize = maxSize;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
