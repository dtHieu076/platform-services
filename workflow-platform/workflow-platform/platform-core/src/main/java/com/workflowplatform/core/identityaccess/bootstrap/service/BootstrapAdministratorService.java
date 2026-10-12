package com.workflowplatform.core.identityaccess.bootstrap.service;

import com.workflowplatform.core.identityaccess.bootstrap.dto.request.BootstrapAdministratorRequest;
import com.workflowplatform.core.identityaccess.bootstrap.dto.response.BootstrapAdministratorResponse;

/**
 * Inbound Port cho Use Case bootstrap admin đầu tiên.
 *
 * <p>Idempotent: gọi nhiều lần với cùng email chỉ tạo 1 tài khoản và
 * đảm bảo role {@code platform_admin} tồn tại.
 */
public interface BootstrapAdministratorService {

  BootstrapAdministratorResponse bootstrap(BootstrapAdministratorRequest request);
}
