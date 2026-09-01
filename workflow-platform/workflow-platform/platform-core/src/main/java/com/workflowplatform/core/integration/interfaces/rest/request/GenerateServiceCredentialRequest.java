package com.workflowplatform.core.integration.interfaces.rest.request;

import java.time.Instant;

public record GenerateServiceCredentialRequest(String label, Instant expiresAt, Boolean revokeExisting) {}
