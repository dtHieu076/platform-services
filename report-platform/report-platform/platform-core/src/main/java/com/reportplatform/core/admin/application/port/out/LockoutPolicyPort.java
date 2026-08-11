package com.reportplatform.core.admin.application.port.out;

import com.reportplatform.core.admin.domain.model.LockoutPolicy;

/** Cấp LockoutPolicy hiện hành (đọc từ platform_config, có default). */
public interface LockoutPolicyPort {
    LockoutPolicy current();
}