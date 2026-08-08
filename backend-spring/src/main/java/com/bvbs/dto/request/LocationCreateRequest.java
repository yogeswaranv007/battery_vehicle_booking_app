package com.bvbs.dto.request;

import jakarta.validation.constraints.NotBlank;

public class LocationCreateRequest {

    @NotBlank(message = "Location name is required")
    private String name;

    private String description;

    public LocationCreateRequest() {}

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
}
