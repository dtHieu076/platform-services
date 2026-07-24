package com.workflowplatform.core.backgroundjob.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BackgroundJobResponse {
    private UUID id;
    private String jobType;
    private String status;

    // PHẦN PHẲNG HÓA MỚI (FLATTENED FIELDS)
    private int matchedCount;
    private int affectedCount;
    private int failedCount;
    private double progress; // Phần trăm tiến độ hoàn thành (0.0 -> 100.0)

    private String errorMessage;
    private Instant createdAt;
    private Instant startedAt; // Khai báo bổ sung thời điểm thực chạy
    private Instant completedAt;

    /**
     * @deprecated Duy trì để tương thích ngược với các phiên bản Client cũ.
     *             Khuyên dùng các trường phẳng (matchedCount, affectedCount,
     *             failedCount) trực tiếp ở lớp ngoài.
     */
    @Deprecated
    private Map<String, Object> result;
}