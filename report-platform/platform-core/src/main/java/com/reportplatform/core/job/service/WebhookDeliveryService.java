package com.reportplatform.core.job.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import com.reportplatform.core.job.entity.ReportJobEntity;

@Service
@RequiredArgsConstructor
public class WebhookDeliveryService {

    /**
     * FUNCTION: sendWebhook(ReportJobEntity job)
     * 
     * PRE-CONDITIONS:
     * - job.status == SUCCESS
     * - job.deliveryPreference.webhookUrl is non-null
     * 
     * STEPS:
     * 1. Deserialize job.deliveryPreference JSON → DeliveryPreference object
     * 2. If webhookUrl is blank: return immediately (no-op)
     * 3. Build webhook payload: {jobId, status, downloadUrl, completedAt}
     * 4. POST to webhookUrl via httpClient (async, fire-and-forget)
     * 5. On HTTP error or timeout: log WARN with jobId + webhookUrl, do NOT throw
     * 
     * POST-CONDITIONS:
     * - Delivery attempted; job.status unchanged regardless of outcome
     * 
     * EXCEPTIONS:
     * - None thrown (fire-and-forget, failure logged only)
     */
    public void sendWebhook(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }
}
