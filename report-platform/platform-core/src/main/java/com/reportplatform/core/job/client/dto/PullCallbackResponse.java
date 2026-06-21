package com.reportplatform.core.job.client.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response Provider trả về cho 1 lời gọi pull callback.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullCallbackResponse {

    /** Dữ liệu thực tế dùng để render báo cáo (payload nguồn). */
    private JsonNode payload;
}