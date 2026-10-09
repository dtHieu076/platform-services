package com.workflowplatform.core.processdefinition.domain.policy;

import org.springframework.stereotype.Component;

@Component
public final class ProcessMigrationPolicy {
  public void validate(boolean compatible, boolean confirmed) {
    if (!compatible) throw new IllegalStateException("MIGRATION_NOT_COMPATIBLE");
    if (!confirmed) throw new IllegalArgumentException("MIGRATION_CONFIRMATION_REQUIRED");
  }
}
