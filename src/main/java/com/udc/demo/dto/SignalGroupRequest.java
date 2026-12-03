package com.udc.demo.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class SignalGroupRequest {

    private String groupName;

    private String description;

    private List<CreateSignalRequest> signals;
}