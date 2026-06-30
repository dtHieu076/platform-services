package com.workflow_platform.sdk.spring;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "platform")
public class PlatformProperties {
    private String url;
    private String apiKey;
    private int timeout = 5000;
}
