package com.udc.demo.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

@Data 
@NoArgsConstructor 
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateDeviceRequest {

    @JsonProperty("common.ALLTYPES_NAME")
    private String name;

    @JsonProperty("common.ALLTYPES_DESCRIPTION")
    private String description = "";

    @JsonProperty("servermain.MULTIPLE_TYPES_DEVICE_DRIVER")
    private String driver = "Modbus TCP/IP Ethernet";

    @JsonProperty("servermain.DEVICE_MODEL")
    private Integer model = 0;

    @JsonProperty("servermain.DEVICE_ID_STRING")
    private String deviceIdString;

    @JsonProperty("servermain.DEVICE_SCAN_MODE_RATE_MS")
    private Integer scanRateMs = 1000;

    @JsonProperty("servermain.DEVICE_CONNECTION_TIMEOUT_SECONDS")
    private Integer connectionTimeoutSeconds = 3;

    @JsonProperty("servermain.DEVICE_REQUEST_TIMEOUT_MILLISECONDS")
    private Integer requestTimeoutMilliseconds = 1000;

    @JsonProperty("servermain.DEVICE_RETRY_ATTEMPTS")
    private Integer retryAttempts = 3;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<CreateSignalRequest> tags = new ArrayList<>();
}