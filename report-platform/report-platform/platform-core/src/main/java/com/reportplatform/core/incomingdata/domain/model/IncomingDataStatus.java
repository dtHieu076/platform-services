package com.reportplatform.core.incomingdata.domain.model;

/**
 * Vòng đời của 1 bản ghi incoming data:
 *   PENDING   — vừa nhận từ provider, chưa có job nào claim
 *   CLAIMED   — 1 job đã claim (lock exclusive) để dùng render
 *   CONSUMED  — job đã render xong, data có thể xoá được
 *   EXPIRED   — quá TTL mà chưa được consume → cleanup scheduler xoá
 */
public enum IncomingDataStatus {
    PENDING,
    CLAIMED,
    CONSUMED,
    EXPIRED;

    public boolean canBeClaimed() { return this == PENDING; }
    public boolean canBeConsumed() { return this == CLAIMED; }
}
