package com.reportplatform.core.job.listener;

import com.reportplatform.core.job.entity.JobStatusHistoryEntity;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.service.JobService;
import com.reportplatform.core.tenant.TenantEntity.TenantStatus;
import com.reportplatform.core.tenant.event.TenantStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TenantStatusChangedListener {

    private final ReportJobRepository reportJobRepository;
    private final JobService jobService;

    @EventListener
    public void onTenantStatusChanged(TenantStatusChangedEvent event) {
        log.info("Received TenantStatusChangedEvent for tenant: {} ({} -> {})",
                event.getTenantId(), event.getOldStatus(), event.getNewStatus());

        if (event.getNewStatus() == TenantStatus.SUSPENDED) {
            log.info("Tenant {} suspended. Commencing auto-cancellation of non-terminal jobs.", event.getTenantId());
            List<ReportJobEntity> activeJobs = reportJobRepository.findNonTerminalJobsByTenant(event.getTenantId());

            for (ReportJobEntity job : activeJobs) {
                try {
                    jobService.transitionStatus(
                            job,
                            ReportJobEntity.JobStatus.CANCELLED,
                            JobStatusHistoryEntity.ActorType.ADMIN,
                            "Auto-cancelled due to Tenant suspension: " +
                                    (event.getReason() != null ? event.getReason().trim() : "No reason provided"));
                } catch (Exception e) {
                    log.error("Failed to transition status for job {}", job.getId(), e);
                }
            }
        }
    }
}