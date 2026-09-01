package com.workflowplatform.core.processdefinition.domain.policy;

public final class ProcessMetadataPolicy {
    public void validate(java.util.List<String> tags) { if (tags != null && tags.size() > 20) throw new IllegalArgumentException("TOO_MANY_TAGS"); }
}
