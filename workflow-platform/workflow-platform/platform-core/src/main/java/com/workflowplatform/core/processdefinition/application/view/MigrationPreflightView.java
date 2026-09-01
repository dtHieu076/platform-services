package com.workflowplatform.core.processdefinition.application.view;

public record MigrationPreflightView(
    boolean compatible, 
    java.util.List<String> blockers, 
    java.util.List<String> warnings
) {}
