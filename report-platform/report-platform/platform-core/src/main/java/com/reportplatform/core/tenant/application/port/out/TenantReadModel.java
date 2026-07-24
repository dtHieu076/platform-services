package com.reportplatform.core.tenant.application.port.out;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.query.SearchTenantsQuery;
import com.reportplatform.core.tenant.application.view.PageView;
import com.reportplatform.core.tenant.application.view.TenantDetailView;
import com.reportplatform.core.tenant.application.view.TenantSummaryView;

import java.util.Optional;

/**
 * READ side — trả về View DTO.
 * §9.2 — impl bằng JdbcTemplate + SQL tay.
 */
public interface TenantReadModel {

    Optional<TenantDetailView> findDetail(TenantId id);

    PageView<TenantSummaryView> search(SearchTenantsQuery query);
}
