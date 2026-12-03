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
public class CreateMqttClientRequest {

        @JsonProperty("common.ALLTYPES_NAME")
        private String name;

        @JsonProperty("common.ALLTYPES_DESCRIPTION")
        private String description = "";

        @JsonProperty("iot_gateway.AGENTTYPES_ENABLED")
        private Boolean enabled = true;

        @JsonProperty("iot_gateway.MQTT_CLIENT_URL")
        private String brokerUrl;

        @JsonProperty("iot_gateway.MQTT_CLIENT_TOPIC")
        private String topic;

        @JsonProperty("iot_gateway.MQTT_CLIENT_QOS")
        private Integer qos = 1;

        /**
         * 0 = Interval/Cycle
         * 1 = On Change
         */
        @JsonProperty("iot_gateway.AGENTTYPES_PUBLISH_TYPE")
        private Integer publishType = 0;

        /**
         * Required when publishType = 0
         */
        @JsonProperty("iot_gateway.AGENTTYPES_RATE_MS")
        private Long rateMs = 5000L;

        /**
         * 0 = Wide
         * 1 = Narrow
         */
        @JsonProperty("iot_gateway.AGENTTYPES_PUBLISH_FORMAT")
        private Integer publishFormat = 1;

        @JsonProperty("iot_gateway.MQTT_CLIENT_CLIENT_ID")
        private String clientId;

        @JsonProperty("iot_gateway.MQTT_CLIENT_USERNAME")
        private String username;

        @JsonProperty("iot_gateway.MQTT_CLIENT_PASSWORD")
        private String password;
}