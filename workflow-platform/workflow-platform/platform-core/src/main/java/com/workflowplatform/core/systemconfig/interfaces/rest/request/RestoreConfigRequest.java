package com.workflowplatform.core.systemconfig.interfaces.rest.request;

import java.util.Map;

public record RestoreConfigRequest(Map<String, Object> config, Boolean dryRun, String reason) {
}
