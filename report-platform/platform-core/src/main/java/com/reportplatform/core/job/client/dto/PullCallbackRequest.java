package com.reportplatform.core.job.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request gửi tới Provider khi hệ thống chủ động "pull" dữ liệu (khác với
 * Push, nơi Provider tự đẩy data vào incoming_data). Provider expose 1
 * callbackUrl nhận POST request này và trả về PullCallbackResponse.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullCallbackRequest {

    /**
     * correlationId của job — Provider dùng để xác định đúng tập dữ liệu cần trả.
     */
    private String correlationId;

    /** reportCode liên kết — giúp Provider biết loại báo cáo đang được yêu cầu. */
    private String reportCode;

    /**
     * Tenant sở hữu job — Provider có thể dùng để scoping dữ liệu nội bộ của họ.
     */
    private String tenantId;
}