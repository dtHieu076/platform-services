package com.reportplatform.core.job.service;

import com.reportplatform.core.incomingdata.IncomingDataEntity;
import com.reportplatform.core.incomingdata.IncomingDataService;
import com.reportplatform.core.job.client.PullCallbackClient;
import com.reportplatform.core.job.client.dto.PullCallbackResponse;
import com.reportplatform.core.job.entity.JobStatusHistoryEntity;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.entity.RetryAttemptEntity;
import com.reportplatform.core.provider.ProviderRegistrationEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataResolutionService {

    private final IncomingDataService incomingDataService;
    private final PullCallbackClient pullCallbackClient;

    @Autowired
    @Lazy
    private RetryService retryService;

    @Autowired
    @Lazy 
    private JobService jobService;

    /**
     * FUNCTION: resolve(ReportJobEntity job)
     *
     * STEPS:
     * 1. Transition job to RESOLVING_DATA via jobService.transitionStatus()
     * 2. If job.correlationId is non-null: query
     * incomingDataService.findWaitingByCorrelationId(tenantId, correlationId)
     * -> if found: call markResolved(job, incomingData); return
     * 3. If provider is configured for PULL
     * (job.reportDefinitionVersion.providerRegistration
     * != null and has callbackUrl): invoke pullCallbackClient.pull(job,
     * callbackUrl, timeoutMs)
     * -> on success: call markResolved(job, response.payload)
     * -> on transient failure: call retryService.scheduleRetry(job, PULL,
     * exception)
     * 4. [CONFIRMED inline-data flow] If no correlationId AND no PULL provider:
     * treat job.params as the data to render — transition straight to PROCESSING,
     * set resolvedDataPayload = job.params, log INFO for visibility.
     *
     * EXCEPTIONS:
     * - None thrown — all errors routed through retryService
     */
    @Transactional
    public void resolve(ReportJobEntity job) {
        jobService.transitionStatus(job, ReportJobEntity.JobStatus.RESOLVING_DATA,
                JobStatusHistoryEntity.ActorType.SYSTEM, null);

        // STEP 2: try matching already-pushed IncomingData by correlationId
        if (job.getCorrelationId() != null) {
            Optional<IncomingDataEntity> waiting = incomingDataService.findWaitingByCorrelationId(
                    job.getTenant().getId(), job.getCorrelationId());

            if (waiting.isPresent()) {
                markResolved(job, waiting.get());
                return;
            }
        }

        ProviderRegistrationEntity provider = job.getReportDefinitionVersion() != null
                ? job.getReportDefinitionVersion().getProviderRegistration()
                : null;
        boolean hasPullCapability = provider != null && provider.getCallbackUrl() != null
                && !provider.getCallbackUrl().isBlank();

        // STEP 3: provider configured for PULL — actively fetch data
        if (hasPullCapability) {
            try {
                PullCallbackResponse response = pullCallbackClient.pull(
                        job, provider.getCallbackUrl(), provider.getTimeoutMs());

                String payload = response.getPayload() != null ? response.getPayload().toString() : null;
                markResolvedWithPayload(job, payload);
            } catch (Exception e) {
                retryService.scheduleRetry(job, RetryAttemptEntity.AttemptType.PULL, e);
            }
            return;
        }

        // STEP 4 [CONFIRMED]: no correlationId and no PULL provider -> inline-data
        // flow.
        // job.params already contains the data needed to render — no external
        // source to wait for. Move straight to PROCESSING.
        if (job.getCorrelationId() == null) {
            log.info("Job {} has no correlationId and no PULL-capable provider — " +
                    "treating as inline-data flow, using job.params as resolvedDataPayload",
                    job.getId());
            markResolvedWithPayload(job, job.getParams());
            return;
        }

        // job has a correlationId but no IncomingData has arrived yet, and no PULL
        // provider to actively fetch it — leave job in RESOLVING_DATA, waiting for
        // ProviderService.pushData() to resume it later.
    }

    /**
     * FUNCTION: markResolved(ReportJobEntity job, IncomingDataEntity incomingData)
     *
     * CHANGED signature vs. original spec (markResolved(job, String data)) —
     * confirmed: needs the IncomingDataEntity itself (not just the payload
     * string) to obtain dataId for incomingDataService.markResolved(dataId, job).
     *
     * STEPS:
     * 1. Call incomingDataService.markResolved(incomingData.getId(), job) — sets
     * claimedByJob
     * 2. Set job.resolvedDataPayload = incomingData.payload
     * 3. Transition job to PROCESSING via jobService.transitionStatus(job,
     * PROCESSING, SYSTEM, null)
     *
     * EXCEPTIONS:
     * - None
     */
    @Transactional
    public void markResolved(ReportJobEntity job, IncomingDataEntity incomingData) {
        incomingDataService.markResolved(incomingData.getId(), job);
        markResolvedWithPayload(job, incomingData.getPayload());
    }

    /**
     * Helper interno dùng chung cho cả 3 nguồn dữ liệu (IncomingData, Pull
     * callback response, inline job.params): set payload + transition PROCESSING.
     */
    private void markResolvedWithPayload(ReportJobEntity job, String payload) {
        job.setResolvedDataPayload(payload);
        jobService.transitionStatus(job, ReportJobEntity.JobStatus.PROCESSING,
                JobStatusHistoryEntity.ActorType.SYSTEM, null);
    }
}
