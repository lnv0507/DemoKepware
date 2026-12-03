package com.udc.demo.dto;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@Setter
public class CreateChannelRequest {

    @JsonProperty("common.ALLTYPES_NAME")
    private String name;

    @JsonProperty("servermain.MULTIPLE_TYPES_DEVICE_DRIVER")
    private String driver;

    @JsonProperty("common.ALLTYPES_DESCRIPTION")
    private String description = "";

    private final Map<String, Object> additionalProperties = new LinkedHashMap<>();

    @JsonAnySetter
    public void addProperty(String key, Object value) {
        additionalProperties.put(key, value);
    }

    @JsonAnyGetter
    public Map<String, Object> getAdditionalProperties() {
        return additionalProperties;
    }
}