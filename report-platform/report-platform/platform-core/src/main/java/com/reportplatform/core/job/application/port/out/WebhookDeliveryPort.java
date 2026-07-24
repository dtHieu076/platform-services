package com.reportplatform.core.job.application.port.out;

import com.reportplatform.core.job.domain.model.JobId;

import java.util.UUID;

/**
 * Gửi webhook notification tới consumer khi job completed (async).
 * Adapter gọi consumer webhook URL (HMAC-signed).
 */
public interface WebhookDeliveryPort {
    void notifyCompleted(UUID consumerId, JobId jobId, String downloadUrl);
    void notifyFailed(UUID consumerId, JobId jobId, String failureReason);
}
