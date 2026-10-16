package com.workflowplatform.core.systemconfig.service;

import java.util.UUID;

public interface EnvironmentResolver {
  UUID resolve(String environmentName);
}
