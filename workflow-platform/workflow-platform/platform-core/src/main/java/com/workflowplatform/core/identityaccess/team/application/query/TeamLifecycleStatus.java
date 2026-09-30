package com.workflowplatform.core.identityaccess.team.application.query;

public enum TeamLifecycleStatus {

    ACTIVE("active"),
    DELETED("deleted"),
    ALL("all");

    private final String value;

    TeamLifecycleStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}