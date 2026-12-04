package com.udc.demo.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssetEnableResponse {

    private String assetCode;
    private String nodeId;
    private Boolean requestedEnabled;
    private Object readBackValue;
    private boolean matched;
    private String status;
}