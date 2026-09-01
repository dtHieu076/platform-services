package com.workflowplatform.core.processdefinition.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Kiểm soát các quy tắc triển khai quy trình và chống xung đột định danh
 */
public final class ProcessDeploymentPolicy {

    /* Chặn triển khai nếu phát sinh lỗi cú pháp, thiếu topic hoặc sai FEEL */
    public void validateParseResult(boolean valid, List<String> errors) {
        if (!valid && errors != null && !errors.isEmpty()) {
            throw BusinessException.of(
                    ErrorCode.BPMN_VALIDATION_FAILED,
                    "BPMN validation failed: " + String.join("; ", errors)
            );
        }
    }

    /* Chống ghi đề trùng  xuyên team */
    public void validateCrossTeamConflict(UUID existingOwnerTeamId, UUID requestedOwnerTeamId) {
        if (existingOwnerTeamId != null && !Objects.equals(existingOwnerTeamId, requestedOwnerTeamId)) {
            throw BusinessException.of(
                    ErrorCode.PROCESS_KEY_OWNER_CONFLICT,
                    "Process definition already exists and is managed by another team."
            );
        }
    }
}
