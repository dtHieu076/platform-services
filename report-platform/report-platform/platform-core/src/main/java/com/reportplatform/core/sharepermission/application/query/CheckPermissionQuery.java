package com.reportplatform.core.sharepermission.application.query;

import com.reportplatform.core.sharepermission.domain.model.PermissionType;

import java.util.UUID;

/**
 * Job service dùng khi consumer submit report:
 * "tenant X có quyền EXECUTE trên definition Y không?"
 */
public record CheckPermissionQuery(UUID granteeTenantId, UUID definitionId, PermissionType requiredType) {}
