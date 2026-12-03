package com.udc.demo.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class AssetRequest {

    private String channelName;

    private String assetCode;

    private String description;

    private String ipAddress;

    private List<CreateSignalRequest> tags;
}