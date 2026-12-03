package com.udc.demo.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
public class UpdateKepwareResourceRequest {

    private final Map<String, Object> properties = new LinkedHashMap<>();

    @JsonAnySetter
    public void addProperty(
            String propertyName,
            Object value) {

        properties.put(propertyName, value);
    }

    public boolean isEmpty() {
        return properties.isEmpty();
    }
}