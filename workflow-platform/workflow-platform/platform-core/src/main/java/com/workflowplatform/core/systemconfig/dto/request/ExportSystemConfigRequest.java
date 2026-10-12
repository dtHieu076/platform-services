package com.workflowplatform.core.systemconfig.dto.request;

public record ExportSystemConfigRequest(Boolean includeSecrets) {

  public boolean includeSecretsOrDefault() {
    return Boolean.TRUE.equals(includeSecrets);
  }
}
