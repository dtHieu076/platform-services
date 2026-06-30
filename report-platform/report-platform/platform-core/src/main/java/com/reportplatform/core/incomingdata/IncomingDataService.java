package com.reportplatform.core.incomingdata;

import com.reportplatform.core.job.entity.ReportJobEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IncomingDataService {

    private final IncomingDataRepository incomingDataRepository;

    /**
     * Dịch vụ 1: Lưu trữ và thiết lập thời gian sống (TTL) cho dữ liệu đệm mới.
     *
     * @param data Thực thể dữ liệu đệm chứa payload và correlationId nhận từ
     *             Provider.
     * @return Thực thể IncomingDataEntity đã lưu hoàn thiện kèm timestamps.
     */
    @Transactional
    public IncomingDataEntity save(IncomingDataEntity data) {
        Instant now = Instant.now();
        data.setReceivedAt(now);
        // Thiết lập TTL mặc định là 1 giờ để tự động giải phóng nếu không có Job nào
        // claim
        data.setExpiresAt(now.plus(1, ChronoUnit.HOURS));
        return incomingDataRepository.save(data);
    }

    /**
     * Dịch vụ 2: Truy xuất dữ liệu đệm chưa được bất kỳ Job nào claim.
     *
     * @param tenantId      ID của Tenant sở hữu tác vụ (Cô lập Tenant).
     * @param correlationId Mã liên kết nghiệp vụ để khớp nối.
     * @return Optional chứa IncomingDataEntity thỏa mãn điều kiện, hoặc rỗng.
     */
    @Transactional(readOnly = true)
    public Optional<IncomingDataEntity> findWaitingByCorrelationId(UUID tenantId, String correlationId) {
        return incomingDataRepository.findWaitingByCorrelationId(tenantId, correlationId);
    }

    /**
     * Dịch vụ 3: Đánh dấu dữ liệu tạm đã được Job báo cáo claim sử dụng.
     *
     * @param dataId Mã bản ghi dữ liệu đệm (id của incoming_data).
     * @param job    Thực thể Job báo cáo đang claim dữ liệu này.
     */
    @Transactional
    public void markResolved(UUID dataId, ReportJobEntity job) {
        // Cập nhật cột claimed_by_job_id.
        // Repository sử dụng @Modifying(clearAutomatically=true,
        // flushAutomatically=true)
        // để đồng bộ nhanh bộ nhớ đệm Hibernate (JPA Persistence Context), tránh lỗi
        // lệch dữ liệu.
        incomingDataRepository.markResolved(dataId, job);
    }
}