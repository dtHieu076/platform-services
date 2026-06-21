package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WebhookDeliveryService {

    /**
     * PRE-CONDITIONS:
     * - Job is SUCCESS
     * - deliveryPreference.webhookUrl is configured
     *
     * STEP 1: Build webhook payload with job result
     * STEP 2: Send async HTTP POST to webhookUrl
     * STEP 3: On failure, log but don't affect job status
     *
     * EXCEPTIONS:
     * - None (failure is logged but job status remains SUCCESS)
     */
    public void sendWebhook(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }
}
