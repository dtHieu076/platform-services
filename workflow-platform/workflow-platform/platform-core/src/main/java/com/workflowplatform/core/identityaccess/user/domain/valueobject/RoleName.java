package com.workflowplatform.core.identityaccess.user.domain.valueobject;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record RoleName(String value) {
    private static final Pattern ROLE = Pattern.compile("^[a-z][a-z0-9_\\-]{1,63}$");

    public RoleName {
        Objects.requireNonNull(value, "roleName");
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!ROLE.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid role name: " + value);
        }
    }

    public static RoleName of(String value) {
        return new RoleName(value);
    }
}