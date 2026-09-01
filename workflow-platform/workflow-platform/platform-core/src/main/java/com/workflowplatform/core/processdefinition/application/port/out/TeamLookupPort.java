package com.workflowplatform.core.processdefinition.application.port.out;

import java.util.UUID;

/**
 * Outbound Port: Tra cứu thông tin đội ngũ quản lý (Owner Team) từ module
 * Team/Identity.
 */
public interface TeamLookupPort {

    /**
     * Kiểm tra team có tồn tại và đang hoạt động hay không.
     */
    boolean exists(UUID teamId);

    /**
     * Lấy tên hiển thị của team theo ID.
     */
    String displayName(UUID teamId);
}