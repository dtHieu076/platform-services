package com.workflowplatform.core.identityaccess.user.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Outbound Port giao tiếp kho lưu trữ lịch sử mật khẩu (Password History - US-055 S4).
 */
public interface PasswordHistoryRepositoryPort {

    /**
     * Lấy danh sách các mã băm mật khẩu gần đây nhất của người dùng theo thứ tự thời gian giảm dần.
     */
    List<String> findRecentPasswordHashes(UUID userId, int limit);

    /**
     * Lưu bản ghi mã băm mật khẩu cũ vào bảng lịch sử.
     */
    void recordPasswordHistory(UUID userId, String passwordHash, Instant createdAt);

    /**
     * Dọn dẹp chỉ giữ lại tối đa keepCount bản ghi lịch sử mới nhất của người dùng.
     */
    void trimPasswordHistory(UUID userId, int keepCount);
}
