package com.udc.demo.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssetEnableRequest {

    private String nodeId;

    private Boolean enabled;
}