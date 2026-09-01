package com.workflowplatform.core.integration.domain.valueobject;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.regex.Pattern;

/**
 * Value Object tự thẩm định định dạng Topic Kafka.
 */
public record KafkaTopicName(String value) {

    private static final Pattern KAFKA_TOPIC_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]+$");

    public KafkaTopicName {
        if (value != null) {
            value = value.trim();
            if (value.isBlank()) {
                value = null;
            } else {
                if (value.length() > 255 || !KAFKA_TOPIC_PATTERN.matcher(value).matches()) {
                    throw new BusinessException(
                            ErrorCode.INVALID_TRANSPORT_CONFIG,
                            "Tên Kafka Topic '" + value + "' không hợp lệ. Độ dài tối đa 255 ký tự và chỉ chứa chữ, số, dấu '.', '_' hoặc '-'."
                    );
                }
            }
        }
    }

    public static KafkaTopicName of(String value) {
        return new KafkaTopicName(value);
    }
}
