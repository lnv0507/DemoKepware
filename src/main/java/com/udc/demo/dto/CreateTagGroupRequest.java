package com.udc.demo.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateTagGroupRequest {

    @JsonProperty("common.ALLTYPES_NAME")
    private String name;

    @JsonProperty("common.ALLTYPES_DESCRIPTION")
    private String description = "";
}
