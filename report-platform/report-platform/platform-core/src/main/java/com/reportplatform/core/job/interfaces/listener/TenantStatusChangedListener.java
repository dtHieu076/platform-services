package com.reportplatform.core.job.interfaces.listener;

import com.reportplatform.core.job.infrastructure.persistence.entity.ReportJobJpaEntity;
import com.reportplatform.core.job.infrastructure.persistence.repository.ReportJobSpringDataRepository;
import com.reportplatform.core.job.application.command.CancelJobCommand;
import com.reportplatform.core.job.application.port.in.CancelJobUseCase;
import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.tenant.domain.event.TenantStatusChangedEvent;
import com.reportplatform.core.tenant.domain.model.TenantStatus;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * §8.2 — Cross-feature event listener.
 * Khi tenant chuyển SUSPENDED → cancel tất cả job đang chạy của tenant đó.
 *
 * <p>Listener thuộc interfaces/listener (driving adapter). Nhận
 * {@code tenant.domain.event.TenantStatusChangedEvent} (event contract cross-feature).
 * Payload chỉ chứa VO (TenantId + status) — không phải aggregate (§6 R13).
 *
 * <p>Gọi CancelJobUseCase (không mutate trực tiếp) → tôn trọng ranh giới.
 */
@Component
public class TenantStatusChangedListener {

    private static final Logger log = LoggerFactory.getLogger(TenantStatusChangedListener.class);

    private final ReportJobSpringDataRepository jobJpaRepository;
    private final CancelJobUseCase cancelJobUseCase;

    public TenantStatusChangedListener(ReportJobSpringDataRepository jobJpaRepository,
                                       CancelJobUseCase cancelJobUseCase) {
        this.jobJpaRepository = Objects.requireNonNull(jobJpaRepository);
        this.cancelJobUseCase = Objects.requireNonNull(cancelJobUseCase);
    }

    @EventListener
    public void onTenantStatusChanged(TenantStatusChangedEvent event) {
        if (event.newStatus() != TenantStatus.SUSPENDED) {
            return;
        }
        var tenantId = event.tenantId().value();
        List<ReportJobJpaEntity> jobs = jobJpaRepository.findAll(PageRequest.of(0, 500)).getContent();
        for (ReportJobJpaEntity e : jobs) {
            if (!e.getTenantId().equals(tenantId)) continue;
            JobStatus status = JobStatus.valueOf(e.getStatus());
            if (status.canCancel()) {
                try {
                    cancelJobUseCase.execute(new CancelJobCommand(e.getId(),
                            "tenant suspended: " + event.reason()));
                } catch (RuntimeException ex) {
                    log.warn("Failed to cancel job {} on tenant suspend: {}", e.getId(), ex.getMessage());
                }
            }
        }
        log.info("Processed tenant {} suspension: cancelled running jobs", tenantId);
    }
}
