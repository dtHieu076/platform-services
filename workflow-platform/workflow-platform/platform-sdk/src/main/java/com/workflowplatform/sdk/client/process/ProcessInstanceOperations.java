package com.workflowplatform.sdk.client.process;

import com.workflowplatform.sdk.dto.process.CancelInstanceRequest;
import com.workflowplatform.sdk.dto.process.CancelInstanceResponse;
import com.workflowplatform.sdk.dto.process.ProcessInstanceDetailResponse;
import com.workflowplatform.sdk.dto.process.ProcessInstanceHistoryResponse;
import com.workflowplatform.sdk.dto.process.ProcessInstanceResponse;
import com.workflowplatform.sdk.dto.process.StartProcessInstanceRequest;

/**
 * Process instance lifecycle API surface (US-072, US-075).
 *
 * <p>Accessed via {@code client.processInstance()}. Unlike the job APIs,
 * these are Platform-level endpoints (path {@code /process-instances},
 * NOT under {@code /sdk/*}) and are usable by both AdminUI users and
 * satellite services — the SDK simply attaches the X-Api-Key header
 * used by service callers.
 */
public interface ProcessInstanceOperations {

    /**
     * Starts a new process instance from a deployed BPMN definition
     * (US-072).
     *
     * @param request non-null; {@code processKey} is mandatory
     * @return the newly created instance's identifying fields
     */
    ProcessInstanceResponse start(StartProcessInstanceRequest request);

    /**
     * Fetches the full detail of an existing process instance.
     *
     * @param instanceId the Platform-side instance id (never the Zeebe
     *                   long key); must not be null or blank
     */
    ProcessInstanceDetailResponse get(String instanceId);

    /**
     * Terminates a process instance (US-075). A non-blank {@code reason}
     * is enforced by the SDK before the request is dispatched.
     *
     * @param instanceId the Platform-side instance id
     * @param request non-null; {@code reason} is mandatory
     */
    CancelInstanceResponse cancel(String instanceId, CancelInstanceRequest request);
/**
     * Lấy chuỗi dữ liệu XML sơ đồ của thực thể quy trình.
     */
    String getBpmnXml(String instanceId);

    /**
     * Lấy lịch sử thực thi chi tiết của thực thể quy trình.
     */
    ProcessInstanceHistoryResponse getHistory(String instanceId);
}