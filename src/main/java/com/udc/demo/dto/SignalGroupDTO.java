package com.udc.demo.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SignalGroupDTO {

    private String oldGroupName;

    @Pattern(regexp = "^$|^[A-Za-z][A-Za-z0-9_-]*$",
            message = "groupName: letters, digits, '_' or '-' only")
    @JsonAlias({"name", "common.ALLTYPES_NAME"})
    private String groupName;

    @JsonAlias("common.ALLTYPES_DESCRIPTION")
    private String description;

    @Valid
    @JsonAlias("tags")
    private List<AssetDTO.TagDTO> signals;

    @JsonAlias("removeTags")
    private List<String> removeSignals;

    @Valid
    private AssetDTO.MqttDTO mqtt;
}
