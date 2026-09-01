package com.workflowplatform.core.backgroundjob.domain.valueobject;

import java.util.Objects;

public record BackgroundJobItemStatus(String value) {
    public static final BackgroundJobItemStatus PENDING = new BackgroundJobItemStatus("pending");
    public static final BackgroundJobItemStatus SUCCESS = new BackgroundJobItemStatus("success");
    public static final BackgroundJobItemStatus FAILED = new BackgroundJobItemStatus("failed");
    public BackgroundJobItemStatus { Objects.requireNonNull(value, "status"); value = value.trim().toLowerCase(); }
}
