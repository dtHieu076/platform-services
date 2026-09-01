package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public record IssuerUrl(String value) {
    public IssuerUrl { java.util.Objects.requireNonNull(value, "issuerUrl"); value = value.trim(); if (!value.startsWith("https://")) throw new IllegalArgumentException("issuerUrl must start with https://"); }
    public static IssuerUrl of(String value) { return new IssuerUrl(value); }
}
