package com.workflowplatform.core.jobgateway.wiring;

import com.workflowplatform.core.integration.application.port.out.ServiceApiKeyAuthenticationPort;
import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceWorkerAuthorizationPort;
import com.workflowplatform.core.jobgateway.infrastructure.integration.IntegrationServiceCredentialAuthenticationAdapter;
import com.workflowplatform.core.jobgateway.infrastructure.integration.IntegrationServiceWorkerAuthorizationAdapter;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobGatewayIntegrationConfig {

  @Bean
  ServiceCredentialAuthenticationPort jobGatewayServiceCredentialAuthenticationPort(
      ServiceApiKeyAuthenticationPort apiKeyAuthentication, EnvironmentResolver environments) {
    return new IntegrationServiceCredentialAuthenticationAdapter(
        apiKeyAuthentication, environments);
  }

  @Bean
  ServiceWorkerAuthorizationPort jobGatewayServiceWorkerAuthorizationPort(
      ServiceTopicPermissionRepositoryPort permissions, TopicRepositoryPort topics) {
    return new IntegrationServiceWorkerAuthorizationAdapter(permissions, topics);
  }
}
