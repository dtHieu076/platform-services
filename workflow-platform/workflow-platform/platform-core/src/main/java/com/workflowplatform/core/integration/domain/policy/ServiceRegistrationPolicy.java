package com.workflowplatform.core.integration.domain.policy;

import com.workflowplatform.core.integration.domain.valueobject.CommunicationMode;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.UUID;

/**
 * Domain Policy thẩm định toàn bộ quy tắc nghiệp vụ khi đăng ký Service vệ tinh (BR-002, BR-024, BR-028, UC-SM-01).
 */
public final class ServiceRegistrationPolicy {

    public void validateUniqueName(boolean nameExists, String serviceId) {
        if (nameExists) {
            throw new BusinessException(
                    ErrorCode.SERVICE_NAME_EXISTS,
                    "Tên service đã tồn tại trên hệ thống: " + serviceId
            );
        }
    }

    public void validateOwnerTeam(UUID ownerTeamId, boolean ownerTeamExists) {
        if (ownerTeamId == null) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Đội ngũ sở hữu quản lý Service (Owner Team) là bắt buộc."
            );
        }
        if (!ownerTeamExists) {
            throw new BusinessException(
                    ErrorCode.TEAM_NOT_FOUND,
                    "Đội ngũ nghiệp vụ (Owner Team) không tồn tại hoặc không hợp lệ."
            );
        }
    }

    public void validateTransport(
            CommunicationMode communicationMode,
            String kafkaCommandTopic,
            String kafkaResultTopic
    ) {
        if (communicationMode == null) {
            throw new BusinessException(
                    ErrorCode.INVALID_TRANSPORT_CONFIG,
                    "Loại kênh giao tiếp của Service là bắt buộc."
            );
        }

        if (communicationMode == CommunicationMode.KAFKA) {
            if (kafkaCommandTopic == null || kafkaCommandTopic.isBlank() ||
                kafkaResultTopic == null || kafkaResultTopic.isBlank()) {
                throw new BusinessException(
                        ErrorCode.INVALID_TRANSPORT_CONFIG,
                        "Khi chọn kênh giao tiếp Kafka, bắt buộc cung cấp đầy đủ kafkaCommandTopic và kafkaResultTopic."
                );
            }
        }
    }
}
