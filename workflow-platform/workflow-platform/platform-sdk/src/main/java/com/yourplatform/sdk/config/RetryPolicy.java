package com.yourplatform.sdk.config;

import java.time.Duration;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class RetryPolicy {

    int maxAttempts;
    Duration backoff;

    public static RetryPolicy defaultPolicy() {
        return RetryPolicy.builder()
                .maxAttempts(3)
                .backoff(Duration.ofMillis(500))
                .build();
    }
}
