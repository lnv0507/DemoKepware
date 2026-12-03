package com.udc.demo.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateMqttIotItemRequest {

    @JsonProperty("common.ALLTYPES_NAME")
    private String name;

    @JsonProperty("common.ALLTYPES_DESCRIPTION")
    private String description = "";

    @JsonProperty("iot_gateway.IOT_ITEM_SERVER_TAG")
    private String tagPath;

    @JsonProperty("iot_gateway.IOT_ITEM_ENABLED")
    private Boolean enabled = true;

    @JsonProperty("iot_gateway.IOT_ITEM_SEND_EVERY_SCAN")
    private Boolean sendEveryScan = true;
}