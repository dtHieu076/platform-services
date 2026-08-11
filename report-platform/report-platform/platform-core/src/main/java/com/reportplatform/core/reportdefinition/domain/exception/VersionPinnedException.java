package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

/**
 * US-012 S8: version còn Consumer đang PIN (hoặc không xác nhận được usage — fail-safe).
 * Cần force=true kèm reason để cưỡng chế xóa.
 */
public class VersionPinnedException extends RuntimeException implements ConflictException {
    private static final String CODE = "DEFINITION_VERSION_PINNED";
    public VersionPinnedException(ReportDefinitionVersionId versionId, long pinnedConsumers, boolean usageUnavailable) {
        super(usageUnavailable
                ? ("Không xác nhận được Consumer đang pin version " + versionId
                    + " (nguồn usage không khả dụng). Không xóa cứng khi chưa chắc chắn; "
                    + "dùng force=true kèm reason nếu cưỡng chế.")
                : ("Version " + versionId + " còn " + pinnedConsumers
                    + " Consumer đang PIN. Không xóa cứng; dùng force=true kèm reason nếu cưỡng chế."));
    }
    @Override public String errorCode() { return CODE; }
}
