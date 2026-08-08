package com.bvbs.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public class LocationListDto {

    private Long id;

    private String name;

    public LocationListDto() {}

    public LocationListDto(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    @JsonProperty("_id")
    public Long get_id() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
