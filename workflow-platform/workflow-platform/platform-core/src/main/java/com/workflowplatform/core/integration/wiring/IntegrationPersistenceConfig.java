package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.application.port.out.*;
import com.workflowplatform.core.integration.infrastructure.persistence.adapter.*;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.*;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.*;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

@Configuration
public class IntegrationPersistenceConfig {
  @Bean
  ServiceJpaMapper integrationServiceJpaMapper() {
    return new ServiceJpaMapper();
  }

  @Bean
  ServiceCredentialJpaMapper integrationServiceCredentialJpaMapper() {
    return new ServiceCredentialJpaMapper();
  }

  @Bean
  ServiceHealthCheckJpaMapper integrationServiceHealthCheckJpaMapper() {
    return new ServiceHealthCheckJpaMapper();
  }

  @Bean
  ServiceProcessPermissionJpaMapper integrationServiceProcessPermissionJpaMapper() {
    return new ServiceProcessPermissionJpaMapper();
  }

  @Bean
  ServiceTopicPermissionJpaMapper integrationServiceTopicPermissionJpaMapper() {
    return new ServiceTopicPermissionJpaMapper();
  }

  @Bean
  ServiceRepositoryPort integrationServiceRepositoryPort(
      ServiceSpringDataRepository r, ServiceJpaMapper m) {
    return new JpaServiceRepositoryAdapter(r, m);
  }

  @Bean
  ServiceQueryPort integrationServiceQueryPort(
      ServiceSpringDataRepository repository,
      ServiceJpaMapper mapper,
      EnvironmentResolverPort environments,
      TeamLookupPort teams,
      ServiceWorkerCountPort workers,
      ServiceTopicWorkerCountPort topicWorkers,
      ServiceProcessParticipationPort participations,
      ServiceTopicPermissionRepositoryPort topicPermissions,
      ServiceCredentialRepositoryPort credentials,
      ServiceHealthCheckRepositoryPort healthChecks,
      Clock integrationClock,
      @Value("${integration.service.heartbeat-timeout:60s}") Duration heartbeatTimeout) {
    return new JpaServiceQueryAdapter(
        repository,
        mapper,
        environments,
        teams,
        workers,
        topicWorkers,
        participations,
        topicPermissions,
        credentials,
        healthChecks,
        integrationClock,
        heartbeatTimeout);
  }

  @Bean
  ServiceCredentialRepositoryPort integrationServiceCredentialRepositoryPort(
      ServiceCredentialSpringDataRepository r,
      ServiceCredentialJpaMapper m,
      Clock integrationClock) {
    return new JpaServiceCredentialRepositoryAdapter(r, m, integrationClock);
  }

  @Bean
  ServiceHealthCheckRepositoryPort integrationServiceHealthCheckRepositoryPort(
      ServiceHealthCheckSpringDataRepository r, ServiceHealthCheckJpaMapper m) {
    return new JpaServiceHealthCheckRepositoryAdapter(r, m);
  }

  @Bean
  ServiceProcessPermissionRepositoryPort integrationServiceProcessPermissionRepositoryPort(
      ServiceProcessPermissionSpringDataRepository r,
      ServiceProcessPermissionJpaMapper m,
      Clock integrationClock) {
    return new JpaServiceProcessPermissionRepositoryAdapter(r, m, integrationClock);
  }

  @Bean
  ServiceTopicPermissionRepositoryPort integrationServiceTopicPermissionRepositoryPort(
      ServiceTopicPermissionSpringDataRepository r,
      ServiceTopicPermissionJpaMapper m,
      Clock integrationClock) {
    return new JpaServiceTopicPermissionRepositoryAdapter(r, m, integrationClock);
  }
}
