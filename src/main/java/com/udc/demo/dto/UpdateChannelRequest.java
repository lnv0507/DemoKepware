package com.udc.demo.dto;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.LinkedHashMap;
import java.util.Map;

public class UpdateChannelRequest {

    private final Map<String, Object> properties = new LinkedHashMap<>();

    @JsonAnySetter
    public void addProperty(String key, Object value) {
        properties.put(key, value);
    }

    @JsonAnyGetter
    public Map<String, Object> getProperties() {
        return properties;
    }

    @JsonIgnore
    public boolean isEmpty() {
        return properties.isEmpty();
    }
}