package com.udc.demo.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "kepware.retry")
public class KepwareRetryProperties {

    private int maxAttempts = 3;

    private long delayMs = 1000;

    private boolean enabled = true;
}