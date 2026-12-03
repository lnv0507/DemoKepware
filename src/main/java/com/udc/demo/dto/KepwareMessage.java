package com.udc.demo.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class KepwareMessage {

    private Long timestamp;

    private String mode;

    private List<KepwareTagValue> values;
}