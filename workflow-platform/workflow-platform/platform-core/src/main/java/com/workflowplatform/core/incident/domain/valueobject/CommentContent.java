package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;

public record CommentContent(String value) {
    public CommentContent {
        Objects.requireNonNull(value, "commentContent");
        if (value != null) {
            value = value.trim();
            if (value.length() < 1 || value.length() > 2000) throw new IllegalArgumentException("invalid commentContent");
        }
    }
    public static CommentContent of(String value) { return new CommentContent(value); }
}
