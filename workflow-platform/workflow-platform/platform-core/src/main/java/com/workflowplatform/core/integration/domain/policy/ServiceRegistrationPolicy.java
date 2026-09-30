package com.workflowplatform.core.integration.domain.policy;

import com.workflowplatform.core.integration.domain.valueobject.CommunicationMode;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.UUID;

public final class ServiceRegistrationPolicy {

    public void validateUniqueServiceId(boolean serviceIdExists, String serviceId) {
        if (serviceIdExists) {
            throw BusinessException.of(ErrorCode.SERVICE_ID_ALREADY_EXISTS, "Service ID đã tồn tại trong environment hiện tại"
            );
        }
    }

    public void validateOwnerTeam(UUID ownerTeamId, boolean ownerTeamExists) {
        if (ownerTeamId == null || !ownerTeamExists) {
            throw BusinessException.of(
                    ErrorCode.TEAM_NOT_FOUND,
                    "Owner Team không tồn tại hoặc không còn hợp lệ"
            );
        }
    }

    public void validateTransport(
            CommunicationMode communicationMode,
            String kafkaCommandTopic,
            String kafkaResultTopic
    ) {
        if (communicationMode == null) {
            throw validationError("Kênh giao tiếp là bắt buộc");
        }

        boolean hasCommandTopic = hasText(kafkaCommandTopic);
        boolean hasResultTopic = hasText(kafkaResultTopic);

        if (communicationMode == CommunicationMode.KAFKA) {
            if (!hasCommandTopic) {
                throw validationError("Kafka command topic là bắt buộc khi sử dụng Kafka");
            }

            if (!hasResultTopic) {
                throw validationError("Kafka result topic là bắt buộc khi sử dụng Kafka"
                );
            }

            return;
        }

        if (communicationMode == CommunicationMode.REST_POLLING && (hasCommandTopic || hasResultTopic)) {
            throw validationError("Không được cung cấp cấu hình Kafka khi sử dụng REST Polling");
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private BusinessException validationError(String message) {
        return BusinessException.of(ErrorCode.VALIDATION_ERROR, message);
    }
}