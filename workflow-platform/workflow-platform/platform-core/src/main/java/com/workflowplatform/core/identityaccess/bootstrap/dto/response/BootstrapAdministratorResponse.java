package com.workflowplatform.core.identityaccess.bootstrap.dto.response;

import java.util.UUID;

/**
 * Kết quả bootstrap admin.
 *
 * <p>Cho caller biết account có được tạo mới hay không và có gán thêm
 * platform_admin role hay không — dùng để log phù hợp.
 */
public record BootstrapAdministratorResponse(
    UUID userId, String email, boolean created, boolean platformAdminRoleAdded) {}
