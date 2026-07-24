package com.reportplatform.core.tenant.application.port.out;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.domain.model.Tenant;
import com.reportplatform.core.tenant.domain.model.TenantCode;

import java.util.Optional;

/**
 * WRITE side — load/save aggregate nguyên khối.
 * §9.1 — CẤM query filter/pagination phức tạp ở đây.
 */
public interface TenantRepository {

    Optional<Tenant> findById(TenantId id);

    Optional<Tenant> findByCode(TenantCode code);

    boolean existsByCode(TenantCode code);

    Tenant save(Tenant tenant);
}
