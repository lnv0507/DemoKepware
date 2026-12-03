package com.udc.demo.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateSignalRequest {

    @JsonProperty("common.ALLTYPES_NAME")
    private String name;

    @JsonProperty("common.ALLTYPES_DESCRIPTION")
    private String description = "";

    @JsonProperty("servermain.TAG_ADDRESS")
    private String address;

    /*
     * -1 = Default
     * 1 = Boolean
     * 5 = Word
     * 6 = Long
     * 7 = DWord
     * 8 = Float
     * 9 = Double
     */
    @JsonProperty("servermain.TAG_DATA_TYPE")
    private Integer dataType = -1;

    /*
     * Verify these values against the property metadata returned by
     * your Kepware version:
     *
     * 0 commonly represents Read Only
     * 1 commonly represents Read/Write
     */
    @JsonProperty("servermain.TAG_READ_WRITE_ACCESS")
    private Integer readWriteAccess = 0;

    @JsonProperty("servermain.TAG_SCAN_RATE_MILLISECONDS")
    private Integer scanRateMilliseconds = 1000;
}