package com.workflowplatform.core.shared.application.security;

import java.util.Locale;

public enum ActorType {
    USER,
    SERVICE,
    SYSTEM;

    public static ActorType from(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("ACTOR_TYPE_REQUIRED");
        }
        try {
            return ActorType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("ACTOR_TYPE_UNSUPPORTED: " + value, exception);
        }
    }
}
