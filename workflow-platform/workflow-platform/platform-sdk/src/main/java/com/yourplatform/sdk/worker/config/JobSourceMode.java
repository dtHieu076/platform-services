package com.yourplatform.sdk.worker.config;

/**
 * Transport mode by which the SDK receives Jobs from the Platform
 * (Vòng 8 Lượt 2).
 *
 * <p>
 * MVP ships with {@link #HTTP_LONG_POLL} only. {@link #KAFKA} is
 * reserved for V2 — attempting to construct a client with {@code KAFKA}
 * throws {@link UnsupportedOperationException} at wire-up time so
 * mis-configuration fails fast.
 */
public enum JobSourceMode {

    /**
     * Zeebe-style long-poll over HTTP. Default and the only mode implemented today.
     */
    HTTP_LONG_POLL,

    /**
     * Kafka-based push delivery. Reserved for V2 — infrastructure
     * (Zeebe Kafka Exporter, backend JobPublisher, per-service Kafka
     * topics) is not in place yet.
     */
    KAFKA;

    /**
     * Parses a mode string from configuration (typically YAML). Accepts
     * dashes, underscores or camelCase; case-insensitive.
     *
     * @param raw the raw configuration string; may be null or blank
     * @return {@link #HTTP_LONG_POLL} when {@code raw} is null/blank,
     *         otherwise the matching enum constant
     * @throws IllegalArgumentException if {@code raw} does not match a known mode
     */
    public static JobSourceMode fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return HTTP_LONG_POLL;
        }
        String norm = raw.trim().toLowerCase().replace("_", "-");
        return switch (norm) {
            case "http-long-poll", "long-poll", "longpoll", "http", "http-longpoll" -> HTTP_LONG_POLL;
            case "kafka" -> KAFKA;
            default -> throw new IllegalArgumentException(
                    "Unknown job source mode: '" + raw + "'. Expected one of: http-long-poll, kafka.");
        };
    }
}