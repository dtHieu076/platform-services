package com.workflowplatform.core.jobgateway.wiring;

import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceWorkerAuthorizationPort;
import com.workflowplatform.core.jobgateway.infrastructure.integration.IntegrationServiceCredentialAuthenticationAdapter;
import com.workflowplatform.core.jobgateway.infrastructure.integration.IntegrationServiceWorkerAuthorizationAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobGatewayIntegrationConfig {
    @Bean
    ServiceCredentialAuthenticationPort jobGatewayServiceCredentialAuthenticationPort() {
        return new IntegrationServiceCredentialAuthenticationAdapter();
    }

    @Bean
    ServiceWorkerAuthorizationPort jobGatewayServiceWorkerAuthorizationPort() {
        return new IntegrationServiceWorkerAuthorizationAdapter();
    }
}
