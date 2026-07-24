package com.reportplatform.core.sharepermission.application.port.in;

import com.reportplatform.core.sharepermission.application.query.CheckPermissionQuery;

/**
 * Trả về true nếu grantee có quyền yêu cầu (ACTIVE + type khớp hoặc cao hơn).
 * Feature khác (VD job) inject use case này để kiểm tra khi submit report.
 */
public interface CheckPermissionUseCase {
    boolean execute(CheckPermissionQuery query);
}
