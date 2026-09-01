package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public enum AuthenticationStatus {
    ACTIVE("active"), DISABLED("disabled");
    private final String dbValue;
    AuthenticationStatus(String dbValue) { this.dbValue = dbValue; }
    public String dbValue() { return dbValue; }
    public static AuthenticationStatus fromDbValue(String value) {
        if (value == null) return ACTIVE;
        for (AuthenticationStatus status : values()) if (status.dbValue.equalsIgnoreCase(value)) return status;
        throw new IllegalArgumentException("Unknown authentication status: " + value);
    }
}
