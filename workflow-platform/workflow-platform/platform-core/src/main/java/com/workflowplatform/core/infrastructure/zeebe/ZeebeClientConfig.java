package com.workflowplatform.core.infrastructure.zeebe;

import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.ZeebeClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Builds the singleton {@link ZeebeClient} bean from configuration keys.
 */
@Configuration
public class ZeebeClientConfig {

    @Bean(destroyMethod = "close")
    public ZeebeClient zeebeClient(@Value("${platform.zeebe.grpc-address}") String gatewayAddress,
            @Value("${platform.zeebe.plaintext:true}") boolean plaintext) {
        // Step 1: Initialize the Zeebe client builder with the configured gateway
        // address
        ZeebeClientBuilder builder = ZeebeClient.newClientBuilder().gatewayAddress(gatewayAddress);

        // Step 2: Configure communication security parameters based on plaintext/TLS
        // flags
        if (plaintext) {
            builder.usePlaintext();
        }

        // Step 3: Build and return the singleton client instance for reuse across the
        // application lifecycle
        return builder.build();
    }
}