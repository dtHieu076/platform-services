package com.reportplatform.core.admin.interfaces.rest.mapper;

import com.reportplatform.core.admin.application.command.ChangePasswordCommand;
import com.reportplatform.core.admin.application.command.CreateAdminCommand;
import com.reportplatform.core.admin.application.command.LoginCommand;
import com.reportplatform.core.admin.application.command.UpdateAdminStatusCommand;
import com.reportplatform.core.admin.application.view.AdminSummaryView;
import com.reportplatform.core.admin.application.view.AdminView;
import com.reportplatform.core.admin.application.view.LoginResultView;
import com.reportplatform.core.admin.interfaces.rest.dto.request.ChangePasswordRequest;
import com.reportplatform.core.admin.interfaces.rest.dto.request.CreateAdminRequest;
import com.reportplatform.core.admin.interfaces.rest.dto.request.LoginRequest;
import com.reportplatform.core.admin.interfaces.rest.dto.request.UpdateAdminStatusRequest;
import com.reportplatform.core.admin.interfaces.rest.dto.response.AdminResponse;
import com.reportplatform.core.admin.interfaces.rest.dto.response.AdminSummaryResponse;
import com.reportplatform.core.admin.interfaces.rest.dto.response.LoginResponse;
import java.util.UUID;

public final class AdminRestMapper {
    private AdminRestMapper() {}
    public static CreateAdminCommand toCommand(CreateAdminRequest r) {
        return new CreateAdminCommand(r.username(), r.displayName(), r.rawPassword(), r.role(), r.tenantId());
    }
    public static LoginCommand toCommand(LoginRequest r) {
        return new LoginCommand(r.username(), r.rawPassword());
    }
    public static ChangePasswordCommand toCommand(UUID adminId, ChangePasswordRequest r) {
        return new ChangePasswordCommand(adminId, r.currentRawPassword(), r.newRawPassword());
    }
    public static UpdateAdminStatusCommand toCommand(UUID adminId, UpdateAdminStatusRequest r) {
        return new UpdateAdminStatusCommand(adminId, r.newStatus());
    }
    public static AdminResponse toResponse(AdminView v) {
        return new AdminResponse(v.id(), v.username(), v.displayName(),
                v.role(), v.tenantId(), v.status(), v.createdAt(), v.updatedAt());
    }
    public static AdminSummaryResponse toResponse(AdminSummaryView v) {
        return new AdminSummaryResponse(v.id(), v.username(), v.displayName(),
                v.role(), v.tenantId(), v.status(), v.createdAt());
    }
    public static LoginResponse toResponse(LoginResultView v) {
        return new LoginResponse(v.adminId(), v.username(), v.role(), v.tenantId(),
                v.accessToken(), v.expiresAt());
    }
}
