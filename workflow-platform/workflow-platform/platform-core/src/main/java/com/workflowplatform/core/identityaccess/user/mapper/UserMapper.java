package com.workflowplatform.core.identityaccess.user.mapper;

import com.workflowplatform.core.identityaccess.user.dto.PasswordContracts.PasswordChangeResponse;
import com.workflowplatform.core.identityaccess.user.dto.PasswordContracts.PasswordResetResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserDetailResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserLookupResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserProfileResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserResponse;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(UserEntity e, Set<String> roles, Set<UUID> teamIds) {
        if (e == null)
            return null;
        return new UserResponse(
                e.getId(), e.getEmail(), e.getDisplayName(), roles, teamIds,
                e.isDisabled(), e.getCreatedAt(), e.getUpdatedAt(), e.getLastLoginAt());
    }

    public static UserDetailResponse toDetail(
            UserEntity e, Set<String> roles, Set<UUID> teamIds, Map<UUID, String> teamNames) {
        if (e == null)
            return null;
        return new UserDetailResponse(
                e.getId(), e.getEmail(), e.getDisplayName(), roles, teamIds, teamNames,
                e.isDisabled(), e.getCreatedAt(), e.getUpdatedAt(), e.getLastLoginAt());
    }

    public static UserProfileResponse toProfile(UserEntity e, Set<String> roles, Set<UUID> teamIds) {
        if (e == null)
            return null;
        return new UserProfileResponse(
                e.getId(), e.getEmail(), e.getDisplayName(), roles, teamIds, e.getLastLoginAt());
    }

    public static UserLookupResponse toLookup(UserEntity e) {
        if (e == null)
            return null;
        return new UserLookupResponse(e.getId(), e.getEmail(), e.getDisplayName());
    }

    public static PasswordChangeResponse toPasswordChangeResponse(UUID userId, Instant changedAt) {
        return new PasswordChangeResponse(
                userId, changedAt,
                "Đổi mật khẩu thành công. Các phiên làm việc cũ đã bị thu hồi, vui lòng đăng nhập lại.");
    }

    public static PasswordResetResponse toPasswordResetResponse(
            UUID userId, String tempPassword, Instant resetAt, boolean mustChangePassword) {
        return new PasswordResetResponse(
                userId, tempPassword, resetAt, mustChangePassword,
                "CẢNH BÁO: Mật khẩu tạm thời này chỉ hiển thị DUY NHẤT 01 LẦN. "
                        + "Vui lòng sao chép và lưu trữ ngay lập tức.");
    }
}