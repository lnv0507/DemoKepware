package com.udc.demo.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateRestServerRequest {

    @JsonProperty("common.ALLTYPES_NAME")
    private String name;

    @JsonProperty("common.ALLTYPES_DESCRIPTION")
    private String description = "";

    @JsonProperty("iot_gateway.AGENTTYPES_ENABLED")
    private Boolean enabled = true;

    @JsonProperty("iot_gateway.REST_SERVER_PORT")
    private Integer port = 39320;

    @JsonProperty("iot_gateway.REST_SERVER_USE_SSL")
    private Boolean useSsl = false;

    @JsonProperty("iot_gateway.REST_SERVER_ENABLE_WRITE")
    private Boolean enableWrite = true;

    @JsonProperty("iot_gateway.REST_SERVER_ENABLE_READ")
    private Boolean enableRead = true;

    @JsonProperty("iot_gateway.REST_SERVER_ENABLE_BROWSE")
    private Boolean enableBrowse = true;
}