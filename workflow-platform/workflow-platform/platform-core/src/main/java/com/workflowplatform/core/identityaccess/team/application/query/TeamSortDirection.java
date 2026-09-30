package com.workflowplatform.core.identityaccess.team.application.query;

public enum TeamSortDirection {

    ASC("asc"),
    DESC("desc");

    private final String value;

    TeamSortDirection(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}