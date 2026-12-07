package com.udc.demo.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AssetDTO {

    private String seriesNumber;

    @Pattern(regexp = "^$|^[A-Za-z][A-Za-z0-9_-]*$",
            message = "channelName: letters, digits, '_' or '-' only")
    private String channelName;

    private String channelDescription;

    private String driver;

    @Pattern(regexp = "^$|^[A-Za-z][A-Za-z0-9_-]*$",
            message = "deviceName: letters, digits, '_' or '-' only")
    @JsonAlias("assetCode")
    private String deviceName;

    private String description;

    private String ipAddress;

    private String deviceIdString;

    private Integer model;
    private Integer scanRateMs;
    private Integer connectionTimeoutSeconds;
    private Integer requestTimeoutMilliseconds;
    private Integer retryAttempts;

    @Valid
    private List<TagDTO> tags;

    private List<String> removeTags;

    @Valid
    private List<SignalGroupDTO> groups;

    private List<String> removeGroups;

    @Valid
    private MqttDTO mqtt;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TagDTO {

        private String oldName;

        @JsonAlias("common.ALLTYPES_NAME")
        private String name;

        @JsonAlias("common.ALLTYPES_DESCRIPTION")
        private String description;

        @JsonAlias("servermain.TAG_ADDRESS")
        private String address;

        @JsonAlias("servermain.TAG_DATA_TYPE")
        private Integer dataType;

        @JsonAlias("servermain.TAG_READ_WRITE_ACCESS")
        private Integer readWriteAccess;

        @JsonAlias("servermain.TAG_SCAN_RATE_MILLISECONDS")
        private Integer scanRateMilliseconds;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MqttDTO {

        private String brokerUrl;
        private String topic;
        private Integer publishType;
        private Long rateMs;
        private Integer qos;
        private String username;
        private String password;
    }
}
