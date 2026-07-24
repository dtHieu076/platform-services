package com.reportplatform.core.dashboard.application.port.out;

import com.reportplatform.core.dashboard.application.view.TenantStatsView;

/**
 * §8.1 — Cross-feature port. Adapter gọi read side của feature tenant.
 * Chỉ dùng cho dashboard toàn hệ thống.
 */
public interface TenantStatsPort {
    TenantStatsView countByStatus();
}
