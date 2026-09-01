package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigSecretConfig {
    @Bean
    Set<ConfigKey> systemConfigSecretKeys() {
        return Set.of(
                new ConfigKey("zeebe.oauth.client_secret"),
                new ConfigKey("sso.client_secret"),
                new ConfigKey("smtp.password"),
                new ConfigKey("webhook.signing_secret"));
    }
}
