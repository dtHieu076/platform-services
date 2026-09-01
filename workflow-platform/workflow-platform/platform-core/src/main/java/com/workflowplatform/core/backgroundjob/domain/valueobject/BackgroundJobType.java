package com.workflowplatform.core.backgroundjob.domain.valueobject;

import java.util.Objects;

public record BackgroundJobType(String value) {
    public static final BackgroundJobType BULK_RETRY = new BackgroundJobType("bulk_retry");
    public static final BackgroundJobType BULK_TERMINATE = new BackgroundJobType("bulk_terminate");
    public static final BackgroundJobType INSTANCE_MIGRATE = new BackgroundJobType("instance_migrate");
    public static final BackgroundJobType REPORT_EXPORT = new BackgroundJobType("report_export");
    public static final BackgroundJobType CONFIG_RESTORE = new BackgroundJobType("config_restore");

    public BackgroundJobType {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Background job type must not be blank");
        }
    }
}
