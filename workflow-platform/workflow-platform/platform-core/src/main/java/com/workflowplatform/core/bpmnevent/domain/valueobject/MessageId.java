package com.workflowplatform.core.bpmnevent.domain.valueobject;

public record MessageId(String value) {
    public MessageId {
        if (value != null) {
            value = value.trim();
            if (value.length() > 255) {
                throw new IllegalArgumentException("messageId too long");
            }
        }
    }

    public static MessageId of(String value) {
        return new MessageId(value);
    }
}
