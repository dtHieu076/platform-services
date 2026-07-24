package com.workflowplatform.sdk.worker.config;

/**
 * Transport mode by which the SDK receives Jobs from the Platform.
 */
public enum JobSourceMode {

    /**
     * Zeebe-style long-poll over HTTP.
     */
    HTTP_LONG_POLL;

    /**
     * Parses a mode string from configuration.
     */
    public static JobSourceMode fromString(String raw) {
        return HTTP_LONG_POLL;
    }
}
