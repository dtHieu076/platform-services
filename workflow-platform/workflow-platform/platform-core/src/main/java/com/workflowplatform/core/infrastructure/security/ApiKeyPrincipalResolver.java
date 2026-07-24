package com.workflowplatform.core.infrastructure.security;

/**
 * Resolves a raw "X-Api-Key" header value into a {@link CurrentServicePrincipal}.
 * Kept as its own component (rather than inline in the filter) so any other
 * caller (e.g. a future gRPC gateway) can reuse the exact same credential
 * validation logic.
 */
public interface ApiKeyPrincipalResolver {

    /** Validates the given API key and returns the resolved service principal. */
    CurrentServicePrincipal resolve(String rawApiKey);
}
