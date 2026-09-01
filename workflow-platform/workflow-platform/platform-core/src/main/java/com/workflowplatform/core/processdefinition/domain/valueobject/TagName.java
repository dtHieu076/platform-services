package com.workflowplatform.core.processdefinition.domain.valueobject;

public record TagName(String value) {
    public TagName { java.util.Objects.requireNonNull(value,"tagName"); value=value.trim().toLowerCase(java.util.Locale.ROOT); if(!value.matches("^[a-z0-9_-]{1,64}$")) throw new IllegalArgumentException("Invalid tagName"); }
    public static TagName of(String value) { return new TagName(value); }
}
