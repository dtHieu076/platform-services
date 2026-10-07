package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.application.mapper.ServiceCredentialViewMapper;
import com.workflowplatform.core.integration.application.mapper.ServiceViewMapper;
import com.workflowplatform.core.integration.application.port.in.*;
import com.workflowplatform.core.integration.application.port.out.*;
import com.workflowplatform.core.integration.application.usecase.*;
import com.workflowplatform.core.integration.domain.policy.*;
import com.workflowplatform.core.integration.infrastructure.transaction.*;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntegrationTransactionConfig {

  @Bean
  public RegisterServiceUseCase registerServiceUseCase(
      ServiceRepositoryPort services,
      EnvironmentResolverPort environments,
      TeamLookupPort teams,
      ServiceRegistrationPolicy policy,
      IntegrationAuditPort audit,
      ServiceViewMapper mapper,
      ClockPort clockPort) {
    return new TransactionalRegisterServiceUseCase(
        new RegisterServiceHandler(
            services, environments, teams, policy, audit, mapper, clockPort));
  }

  @Bean
  public UpdateServiceUseCase updateServiceUseCase(
      ServiceRepositoryPort services,
      EnvironmentResolverPort environments,
      ServiceViewMapper mapper,
      Clock integrationClock) {
    return new TransactionalUpdateServiceUseCase(
        new UpdateServiceHandler(services, environments, mapper, integrationClock));
  }

  @Bean
  public ActivateServiceUseCase activateServiceUseCase(
      ServiceRepositoryPort services,
      EnvironmentResolverPort environments,
      ServiceLifecyclePolicy policy,
      ServiceViewMapper mapper,
      Clock integrationClock) {
    return new TransactionalActivateServiceUseCase(
        new ActivateServiceHandler(services, environments, policy, mapper, integrationClock));
  }

  @Bean
  public DeactivateServiceUseCase deactivateServiceUseCase(
      ServiceRepositoryPort services,
      EnvironmentResolverPort environments,
      ServiceViewMapper mapper,
      Clock integrationClock) {
    return new TransactionalDeactivateServiceUseCase(
        new DeactivateServiceHandler(services, environments, mapper, integrationClock));
  }

  @Bean
  public DeleteServiceUseCase deleteServiceUseCase(
      ServiceRepositoryPort services,
      EnvironmentResolverPort environments,
      ServiceLifecyclePolicy policy,
      Clock integrationClock) {
    return new TransactionalDeleteServiceUseCase(
        new DeleteServiceHandler(services, environments, policy, integrationClock));
  }

  @Bean
  public GenerateServiceCredentialUseCase generateServiceCredentialUseCase(
      ServiceRepositoryPort services,
      ServiceCredentialRepositoryPort credentials,
      EnvironmentResolverPort environments,
      ApiKeyHashPort apiKeys,
      SecretStorePort secretStore,
      ServiceCredentialPolicy policy,
      Clock integrationClock) {
    return new TransactionalGenerateServiceCredentialUseCase(
        new GenerateServiceCredentialHandler(
            services, credentials, environments, apiKeys, secretStore, policy, integrationClock));
  }

  @Bean
  public ReplaceServiceProcessPermissionsUseCase replaceServiceProcessPermissionsUseCase(
      ServiceRepositoryPort services,
      ServiceProcessPermissionRepositoryPort permissions,
      EnvironmentResolverPort environments,
      ServicePermissionPolicy policy) {
    return new TransactionalReplaceServiceProcessPermissionsUseCase(
        new ReplaceServiceProcessPermissionsHandler(services, permissions, environments, policy));
  }

  @Bean
  public ReplaceServiceTopicPermissionsUseCase replaceServiceTopicPermissionsUseCase(
      ServiceRepositoryPort services,
      ServiceTopicPermissionRepositoryPort permissions,
      EnvironmentResolverPort environments,
      ServicePermissionPolicy policy) {
    return new TransactionalReplaceServiceTopicPermissionsUseCase(
        new ReplaceServiceTopicPermissionsHandler(services, permissions, environments, policy));
  }

  @Bean
  public ListServicesUseCase listServicesUseCase(ServiceQueryPort queries) {
    return new TransactionalListServicesUseCase(new ListServicesHandler(queries));
  }

  @Bean
  public GetServiceByIdUseCase getServiceByIdUseCase(ServiceQueryPort queries) {
    return new TransactionalGetServiceByIdUseCase(new GetServiceByIdHandler(queries));
  }

  @Bean
  public LookupServicesUseCase lookupServicesUseCase(ServiceQueryPort queries) {
    return new TransactionalLookupServicesUseCase(new LookupServicesHandler(queries));
  }

  @Bean
  public ListServiceCredentialsUseCase listServiceCredentialsUseCase(
      ServiceCredentialRepositoryPort credentials, ServiceCredentialViewMapper mapper) {
    return new TransactionalListServiceCredentialsUseCase(
        new ListServiceCredentialsHandler(credentials, mapper));
  }

  @Bean
  public ListServiceHealthChecksUseCase listServiceHealthChecksUseCase(
      ServiceHealthCheckRepositoryPort healthChecks) {
    return new TransactionalListServiceHealthChecksUseCase(
        new ListServiceHealthChecksHandler(healthChecks));
  }

  @Bean
  public ListServiceProcessPermissionsUseCase listServiceProcessPermissionsUseCase(
      ServiceProcessPermissionRepositoryPort permissions) {
    return new TransactionalListServiceProcessPermissionsUseCase(
        new ListServiceProcessPermissionsHandler(permissions));
  }

  @Bean
  public ListServiceTopicPermissionsUseCase listServiceTopicPermissionsUseCase(
      ServiceTopicPermissionRepositoryPort permissions) {
    return new TransactionalListServiceTopicPermissionsUseCase(
        new ListServiceTopicPermissionsHandler(permissions));
  }

  @Bean
  public CheckServiceAvailabilityUseCase checkServiceAvailabilityUseCase(
      EnvironmentResolverPort environments, ServiceQueryPort services) {
    return new TransactionalCheckServiceAvailabilityUseCase(
        new CheckServiceAvailabilityHandler(environments, services));
  }

  @Bean
  public GrantServiceTopicPermissionUseCase grantServiceTopicPermissionUseCase(
      ServiceRepositoryPort services,
      EnvironmentResolverPort environments,
      IntegrationTopicCatalogPort topics,
      ServiceTopicPermissionRepositoryPort permissions,
      IntegrationAuditPort audit) {
    return new TransactionalGrantServiceTopicPermissionUseCase(
        new GrantServiceTopicPermissionHandler(services, environments, topics, permissions, audit));
  }

  @Bean
  public RevokeServiceTopicPermissionUseCase revokeServiceTopicPermissionUseCase(
      ServiceRepositoryPort services,
      EnvironmentResolverPort environments,
      ServiceTopicPermissionRepositoryPort permissions,
      IntegrationAuditPort audit) {
    return new TransactionalRevokeServiceTopicPermissionUseCase(
        new RevokeServiceTopicPermissionHandler(services, environments, permissions, audit));
  }
}
