package com.workflowplatform.core.identityaccess.team.application.query;

public enum TeamSortField {

    NAME("name"),
    DISPLAY_NAME("displayName"),
    CREATED_AT("createdAt"),
    UPDATED_AT("updatedAt");

    private final String value;

    TeamSortField(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}