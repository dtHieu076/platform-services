package com.yourplatform.sdk.domain;

import com.yourplatform.sdk.model.request.CompleteJobRequest;
import com.yourplatform.sdk.model.request.FailJobRequest;
import com.yourplatform.sdk.model.request.FetchJobsRequest;
import com.yourplatform.sdk.model.request.ThrowBpmnErrorRequest;
import com.yourplatform.sdk.model.response.CompleteJobResponse;
import com.yourplatform.sdk.model.response.FailJobResponse;
import com.yourplatform.sdk.model.response.FetchJobsResponse;
import com.yourplatform.sdk.model.response.ThrowBpmnErrorResponse;

public interface JobOperations {
    FetchJobsResponse fetch(FetchJobsRequest request);

    CompleteJobResponse complete(long jobKey, CompleteJobRequest request);

    FailJobResponse fail(long jobKey, FailJobRequest request);

    ThrowBpmnErrorResponse throwBpmnError(long jobKey, ThrowBpmnErrorRequest request);
}
