package com.reportplatform.core.job.client;

import com.reportplatform.core.job.client.dto.PullCallbackRequest;
import com.reportplatform.core.job.client.dto.PullCallbackResponse;
import com.reportplatform.core.job.entity.ReportJobEntity;

import org.springframework.stereotype.Component;

/**
 * Infrastructure facade (infrastructure/http concern)
 * - calls the Provider's callback URL to "pull" data when the job has no waiting IncomingData.
 */
@Component
public class PullCallbackClient {

    /**
     * Calls the Provider's callback URL to fetch data for the job currently in RESOLVING_DATA status.
     */
    public PullCallbackResponse pull(ReportJobEntity job, String callbackUrl, Integer timeoutMs) {
        throw new UnsupportedOperationException("pending");
    }
}