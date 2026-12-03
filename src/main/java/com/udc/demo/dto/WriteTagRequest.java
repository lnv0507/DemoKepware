package com.udc.demo.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class WriteTagRequest {

    private String nodeId;

    private Object value;

    private String dataType;
}