package com.workflowplatform.core.systemconfig.application.query; 

public record ExportSystemConfigQuery(
    String environment,
    boolean includeSecrets
){}
