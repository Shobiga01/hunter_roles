package com.hunter.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public class CreateIcpRequest {

    @NotBlank(message = "ICP name is required")
    private String name;

    private String description;

    private List<String> industries;

    private List<String> hqCountries;

    @Min(value = 0, message = "minSize must be >= 0")
    private Integer minSize;

    @Min(value = 0, message = "maxSize must be >= 0")
    private Integer maxSize;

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
}
