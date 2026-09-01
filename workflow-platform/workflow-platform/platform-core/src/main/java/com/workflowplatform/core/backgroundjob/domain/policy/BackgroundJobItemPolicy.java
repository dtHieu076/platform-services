package com.workflowplatform.core.backgroundjob.domain.policy;

public final class BackgroundJobItemPolicy {
    public void validate(String itemKey) { if (itemKey == null || itemKey.isBlank()) throw new IllegalArgumentException("ITEM_KEY_REQUIRED"); }
}
