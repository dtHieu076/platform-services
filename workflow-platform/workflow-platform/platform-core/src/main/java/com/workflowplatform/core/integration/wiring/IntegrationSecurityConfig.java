package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.application.port.out.ApiKeyHashPort;
import com.workflowplatform.core.integration.application.port.out.CurrentActorPort;
import com.workflowplatform.core.integration.application.port.out.SecretStorePort;
import com.workflowplatform.core.integration.application.port.out.ServiceApiKeyAuthenticationPort;
import com.workflowplatform.core.integration.application.port.out.ServiceCredentialRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.integration.infrastructure.security.CurrentActorAdapter;
import com.workflowplatform.core.integration.infrastructure.security.apikey.ApiKeyHashAdapter;
import com.workflowplatform.core.integration.infrastructure.security.apikey.ApiKeyRequestAuthenticationResolver;
import com.workflowplatform.core.integration.infrastructure.security.apikey.ApiKeyServiceAuthenticationAdapter;
import com.workflowplatform.core.integration.infrastructure.web.security.ApiKeyAuthenticationFilter;
import com.workflowplatform.core.platform.security.context.SecurityContextActorWriter;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Lớp cấu hình Spring Bean (Wiring Config) quản lý các thành phần bảo mật và xác thực API Key cho
 * Module Integration.
 */
@Configuration
public class IntegrationSecurityConfig {

  /** Khởi tạo Adapter chịu trách nhiệm băm (Hash) và so sánh API Key. */
  @Bean
  ApiKeyHashPort integrationApiKeyHashPort() {
    return new ApiKeyHashAdapter();
  }

  /** Khởi tạo Adapter trích xuất thông tin Actor hiện tại trong phạm vi Module Integration. */
  @Bean
  CurrentActorPort integrationCurrentActorPort(ActorContextPort actorContext) {
    return new CurrentActorAdapter(actorContext);
  }

  /**
   * Khởi tạo Bộ giải mã và xác thực API Key Request (kiểm tra tiền tố, thời hạn, trạng thái Service
   * và danh sách Topic được cấp quyền).
   */
  @Bean
  ApiKeyRequestAuthenticationResolver apiKeyRequestAuthenticationResolver(
      ServiceCredentialRepositoryPort credentials,
      ApiKeyHashPort apiKeyHash,
      SecretStorePort secretStore,
      ServiceRepositoryPort services,
      ServiceTopicPermissionRepositoryPort permissions,
      Clock integrationClock) {
    return new ApiKeyRequestAuthenticationResolver(
        credentials, apiKeyHash, secretStore, services, permissions, integrationClock);
  }

  /** Khởi tạo Servlet Filter đánh chặn các HTTP Request chứa Header "X-Api-Key" để xác thực. */
  @Bean
  ApiKeyAuthenticationFilter apiKeyAuthenticationFilter(
      ApiKeyRequestAuthenticationResolver resolver, SecurityContextActorWriter contextWriter) {
    return new ApiKeyAuthenticationFilter(resolver, contextWriter);
  }

  /** Expose ServiceApiKeyAuthenticationPort cho cross-module consumer (jobgateway). */
  @Bean
  ServiceApiKeyAuthenticationPort serviceApiKeyAuthenticationPort(
      ApiKeyRequestAuthenticationResolver resolver, ServiceRepositoryPort services) {
    return new ApiKeyServiceAuthenticationAdapter(resolver, services);
  }
}
