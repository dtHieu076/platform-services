package com.workflow_platform.sdk.config;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PlatformConfig {
    String url;
    String apiKey;
    int timeout;
}
