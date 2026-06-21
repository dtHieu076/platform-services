package com.reportplatform.core.job.client;

import com.reportplatform.core.job.client.dto.PullCallbackRequest;
import com.reportplatform.core.job.client.dto.PullCallbackResponse;
import com.reportplatform.core.job.entity.ReportJobEntity;

import org.springframework.stereotype.Component;

/**
 * Facade hạ tầng (infrastructure/http concern, đặt trong job/client theo đúng
 * cấu trúc package gốc) — gọi callback URL của Provider để "pull" dữ liệu khi
 * job không có sẵn IncomingData đang chờ (xem DataResolutionService.resolve()
 * STEP 3).
 *
 * TODO(infra): triển khai thật dựa trên infrastructure/http.HttpClientConfig
 * (RestClient/WebClient dùng chung) khi package infrastructure hoàn thiện.
 * Hiện để pending vì class này (cùng 2 DTO liên quan) ban đầu là file rỗng
 * trong codebase.
 */
@Component
public class PullCallbackClient {

    /**
     * Gọi callback URL của Provider để lấy dữ liệu cho job đang RESOLVING_DATA.
     *
     * @param job         job đang cần resolve dữ liệu — caller đảm bảo
     *                    job.reportDefinitionVersion.providerRegistration
     *                    không null và có callbackUrl hợp lệ
     * @param callbackUrl URL callback của provider (provider.callbackUrl)
     * @param timeoutMs   timeout riêng theo provider (provider.timeoutMs) —
     *                    đề xuất đã chốt trong logic-contracts.txt Q2: dùng
     *                    per-provider override thay vì timeout mặc định
     *                    toàn cục của HttpClientConfig
     * @return PullCallbackResponse chứa payload nếu Provider trả thành công
     * @throws RuntimeException (hoặc subtype cụ thể khi infra hoàn thiện) nếu
     *                          gọi callback thất bại — caller
     *                          (DataResolutionService.resolve) bắt exception
     *                          này và route qua retryService.scheduleRetry(job,
     *                          PULL, ex)
     */
    public PullCallbackResponse pull(ReportJobEntity job, String callbackUrl, Integer timeoutMs) {
        throw new UnsupportedOperationException("pending");
    }
}