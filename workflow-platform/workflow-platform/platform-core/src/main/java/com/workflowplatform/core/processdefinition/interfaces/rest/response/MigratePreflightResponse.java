package com.workflowplatform.core.processdefinition.interfaces.rest.response;

public record MigratePreflightResponse(boolean compatible, java.util.List<String> blockers, java.util.List<String> warnings) {}
