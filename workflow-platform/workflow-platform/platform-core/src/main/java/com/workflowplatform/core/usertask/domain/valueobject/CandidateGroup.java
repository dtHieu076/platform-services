package com.workflowplatform.core.usertask.domain.valueobject;

public record CandidateGroup(String value) {
    public CandidateGroup {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("CANDIDATE_GROUP_REQUIRED");
        }
        value = value.trim();
    }
    public static CandidateGroup of(String value) { return new CandidateGroup(value); }
}
