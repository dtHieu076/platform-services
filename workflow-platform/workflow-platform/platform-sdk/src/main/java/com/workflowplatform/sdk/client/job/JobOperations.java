package com.workflowplatform.sdk.client.job;

import com.workflowplatform.sdk.dto.job.CompleteJobRequest;
import com.workflowplatform.sdk.dto.job.CompleteJobResponse;
import com.workflowplatform.sdk.dto.job.FailJobRequest;
import com.workflowplatform.sdk.dto.job.FailJobResponse;
import com.workflowplatform.sdk.dto.job.FetchJobsRequest;
import com.workflowplatform.sdk.dto.job.FetchJobsResponse;
import com.workflowplatform.sdk.dto.job.ThrowBpmnErrorRequest;
import com.workflowplatform.sdk.dto.job.ThrowBpmnErrorResponse;

/**
 * Job-lifecycle API surface (US-044, 045, 046, 047).
 *
 * <p>Accessed via {@code client.job()}. The SDK's built-in fetch loop
 * (Vòng 6) drives these methods automatically; end-user code invokes
 * them directly only when running the imperative Tier-1 API or when
 * writing a fully custom worker loop.
 */
public interface JobOperations {

    /**
     * Fetches jobs available for the worker across the requested topics
     * (US-044).
     *
     * <p>Supports Zeebe-style long polling: when the {@code longPollMs}
     * field is set on the request, the call blocks server-side for up
     * to that many milliseconds if no job is immediately available. The
     * SDK's HTTP client extends its own timeout accordingly, see
     * {@code LongPollingSupport}.
     *
     * @param request non-null; {@code workerId} and {@code topicNames}
     *                are mandatory
     * @return the activated jobs and their count; the list may be empty
     *         when the long-poll window expires without any job
     */
    FetchJobsResponse fetch(FetchJobsRequest request);

    /**
     * Reports a job as successfully completed with optional output
     * variables (US-045).
     *
     * @param jobKey the raw Zeebe job key from {@code ActivatedJob.jobKey}
     * @param request non-null; {@code workerId} is mandatory
     */
    CompleteJobResponse complete(long jobKey, CompleteJobRequest request);

    /**
     * Reports a technical failure of a job (US-046). The Platform
     * decrements the retry counter according to the topic's configured
     * policy and opens an incident when retries reach zero.
     *
     * @param jobKey the raw Zeebe job key
     * @param request non-null; {@code workerId} and {@code errorMessage}
     *                are mandatory
     */
    FailJobResponse fail(long jobKey, FailJobRequest request);

    /**
     * Throws a business-level BPMN error (US-047). Requires the given
     * {@code errorCode} to be declared in the deployed BPMN.
     *
     * @param jobKey the raw Zeebe job key
     * @param request non-null; {@code workerId} and {@code errorCode}
     *                are mandatory
     */
    ThrowBpmnErrorResponse throwBpmnError(long jobKey, ThrowBpmnErrorRequest request);
}