package com.yourplatform.core.infrastructure.zeebe;

import io.camunda.zeebe.client.ZeebeClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Builds the singleton {@link ZeebeClient} bean from configuration keys
 * defined under system_configs group="infrastructure"/"engine"
 * (DB spec section 4.3) and mirrored into application.yml at startup.
 * {@link SystemConfigService} triggers a hot-reload of this bean's
 * underlying connection whenever those keys are updated via the API.
 */
@Configuration
public class ZeebeClientConfig {

    @Bean(destroyMethod = "close")
    public ZeebeClient zeebeClient(@Value("${platform.zeebe.grpc-address}") String gatewayAddress,
                                    @Value("${platform.zeebe.plaintext:true}") boolean plaintext) {
        // Step 1: build the client using the gateway address from configuration
        ZeebeClient.Builder builder = ZeebeClient.newClientBuilder().gatewayAddress(gatewayAddress);

        // Step 2: apply the plaintext/TLS setting
        if (plaintext) {
            builder.usePlaintext();
        }

        // Step 3: construct the client — a single shared instance is reused platform-wide
        return builder.build();
    }
}
