package com.reportplatform.core.job.infrastructure.dependency;

import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.job.infrastructure.persistence.repository.ReportJobSpringDataRepository;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.port.out.TenantDependencyContributor;
import com.reportplatform.core.tenant.application.port.out.TenantDependencySnapshot;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Contributor DESCRIBE-ONLY: đếm job CHƯA kết thúc (đang chạy) của tenant để chặn S4.
 * Job không deactivate được → deactivateActiveFor() giữ mặc định = 0.
 *
 * <p>Tập trạng thái "đang chạy" suy ra TRỰC TIẾP từ JobStatus.isTerminal() → tự đồng bộ
 * nếu enum đổi (không hard-code danh sách): non-terminal = SUBMITTED, RESOLVING_DATA,
 * RENDERING, FAILED (FAILED có thể đang chờ retry).
 */
public final class ReportJobTenantDependencyContributor implements TenantDependencyContributor {

    private static final String TYPE = "REPORT_JOB";

    /** Danh sách tên trạng thái non-terminal, tính 1 lần từ enum. */
    private static final List<String> IN_FLIGHT_STATUSES =
            Arrays.stream(JobStatus.values())
                    .filter(s -> !s.isTerminal())
                    .map(Enum::name)
                    .toList();

    private final ReportJobSpringDataRepository springData;

    public ReportJobTenantDependencyContributor(ReportJobSpringDataRepository springData) {
        this.springData = Objects.requireNonNull(springData, "springData");
    }

    @Override
    public TenantDependencySnapshot describe(TenantId tenantId) {
        long count = springData.countByTenantIdAndStatusIn(tenantId.value(), IN_FLIGHT_STATUSES);
        return new TenantDependencySnapshot(TYPE, count);
    }

    // deactivateActiveFor: dùng mặc định = 0 (job không deactivate được ở đây).
}