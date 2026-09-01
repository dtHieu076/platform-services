package com.workflowplatform.core.platform.persistence.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Enables created/updated timestamp population for entities using the auditing listener. */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
