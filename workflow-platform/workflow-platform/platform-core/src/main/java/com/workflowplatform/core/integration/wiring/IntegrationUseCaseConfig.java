package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.application.mapper.*;
import com.workflowplatform.core.integration.domain.policy.*;
import com.workflowplatform.core.integration.interfaces.rest.mapper.ServicePermissionRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntegrationUseCaseConfig {
  @Bean
  ServiceViewMapper serviceViewMapper() {
    return new ServiceViewMapper();
  }

  @Bean
  ServiceCredentialViewMapper serviceCredentialViewMapper() {
    return new ServiceCredentialViewMapper();
  }

  @Bean
  ServiceHealthCheckViewMapper serviceHealthCheckViewMapper() {
    return new ServiceHealthCheckViewMapper();
  }

  @Bean
  ServicePermissionViewMapper servicePermissionViewMapper() {
    return new ServicePermissionViewMapper();
  }

  @Bean
  ServicePermissionRestMapper servicePermissionRestMapper() {
    return new ServicePermissionRestMapper();
  }

  @Bean
  ServiceRegistrationPolicy serviceRegistrationPolicy() {
    return new ServiceRegistrationPolicy();
  }

  @Bean
  ServiceLifecyclePolicy serviceLifecyclePolicy() {
    return new ServiceLifecyclePolicy();
  }

  @Bean
  ServiceCredentialPolicy serviceCredentialPolicy() {
    return new ServiceCredentialPolicy();
  }

  @Bean
  ServicePermissionPolicy servicePermissionPolicy() {
    return new ServicePermissionPolicy();
  }
}
