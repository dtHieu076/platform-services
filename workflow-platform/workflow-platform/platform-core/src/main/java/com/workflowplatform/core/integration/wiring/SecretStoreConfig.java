package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.application.port.out.SecretStorePort;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.SecretBlobSpringDataRepository;
import com.workflowplatform.core.integration.infrastructure.secretstore.LocalSecretStoreAdapter;
import com.workflowplatform.core.platform.security.crypto.EncryptionService;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wiring cho Secret Store capability.
 */
@Configuration
public class SecretStoreConfig {

  @Bean
  @ConditionalOnMissingBean(SecretStorePort.class)
  @ConditionalOnProperty(
      name = "platform.secret-store.provider",
      havingValue = "local",
      matchIfMissing = true)
  SecretStorePort localSecretStorePort(
      SecretBlobSpringDataRepository repository,
      EncryptionService encryptionService,
      Clock integrationClock) {
    return new LocalSecretStoreAdapter(repository, encryptionService, integrationClock);
  }
}
