package com.workflowplatform.core.identityaccess.user.domain.valueobject;

public enum AccountStatus {
    ACTIVE("active"), DISABLED("disabled");
    private final String dbValue;
    AccountStatus(String dbValue) { this.dbValue = dbValue; }
    public String dbValue() { return dbValue; }
    public static AccountStatus fromDbValue(String value) {
        if (value == null) return ACTIVE;
        for (AccountStatus status : values()) if (status.dbValue.equalsIgnoreCase(value)) return status;
        throw new IllegalArgumentException("Unknown account status: " + value);
    }
}
