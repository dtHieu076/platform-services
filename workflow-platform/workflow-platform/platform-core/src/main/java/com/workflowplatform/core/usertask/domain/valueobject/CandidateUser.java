package com.workflowplatform.core.usertask.domain.valueobject;

public record CandidateUser(String value) {
    public CandidateUser {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("CANDIDATE_USER_REQUIRED");
        }
        value = value.trim();
    }
    public static CandidateUser of(String value) { return new CandidateUser(value); }
}
