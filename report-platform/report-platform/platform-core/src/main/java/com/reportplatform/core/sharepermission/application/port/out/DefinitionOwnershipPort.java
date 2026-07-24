package com.reportplatform.core.sharepermission.application.port.out;

import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 — Cross-feature port. Trả về tenantId chủ sở hữu của 1 definition.
 * Adapter thuộc {@code sharepermission/infrastructure} sẽ gọi {@code reportdefinition.application}
 * để lấy thông tin — sharepermission KHÔNG import bất kỳ class nào của reportdefinition.
 */
public interface DefinitionOwnershipPort {
    /** Trả về ownerTenantId, hoặc empty nếu definition không tồn tại. */
    Optional<UUID> findOwnerTenantId(UUID definitionId);
}
