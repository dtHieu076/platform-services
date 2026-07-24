package com.workflowplatform.core.processinstance;

import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.processinstance.dto.BpmnTargetElementResponse;
import com.workflowplatform.core.processinstance.dto.BulkTerminatePreviewRequest;
import com.workflowplatform.core.processinstance.dto.BulkTerminatePreviewResponse;
import com.workflowplatform.core.processinstance.dto.BulkTerminateProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.BulkTerminateResponse;
import com.workflowplatform.core.processinstance.dto.MoveTokenRequest;
import com.workflowplatform.core.processinstance.dto.ProcessInstanceDetailResponse;
import com.workflowplatform.core.processinstance.dto.ProcessInstanceHistoryResponse;
import com.workflowplatform.core.processinstance.dto.ProcessInstanceListItemResponse;
import com.workflowplatform.core.processinstance.dto.ProcessInstanceResponse;
import com.workflowplatform.core.processinstance.dto.ProcessInstanceSummaryResponse;
import com.workflowplatform.core.processinstance.dto.StartProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.TerminateProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.UpdateVariableRequest;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/**
 * Service contract for Process Instance use cases (UC-13 -> UC-23).
 * Implementation dispatches Zeebe gRPC commands (Create/Cancel/SetVariables/
 * ModifyProcessInstance) and reads current state from Platform DB shadow
 * tables.
 */
public interface ProcessInstanceService {

        // UC-13 / UC-14: start a new process instance (user, satellite service or
        // external system)
        ProcessInstanceResponse start(String environment, StartProcessInstanceRequest request);

        // UC-15: list process instances with filters, scoped to caller's teams
        PageResponse<ProcessInstanceListItemResponse> list(String environment, Integer page, Integer pageSize,
                        List<String> status, UUID processDefinitionId,
                        String processKey, String businessKey,
                        UUID startedByServiceId, Instant startedAfter,
                        Instant startedBefore, Boolean hasIncident,
                        String sortBy, String sortDir);

        // UC-16: get process instance detail from Platform DB shadow records
        ProcessInstanceDetailResponse getById(String environment, UUID id, Boolean includeVariables,
                        Boolean includeActiveElements);

        // UC-17: soft-suspend an instance at platform level (no Zeebe call)
        ProcessInstanceResponse suspend(String environment, UUID id);

        // UC-18: resume a previously suspended instance
        ProcessInstanceResponse resume(String environment, UUID id);

        // UC-19: terminate an instance via Zeebe CancelProcessInstanceCommand
        ProcessInstanceResponse terminate(String environment, UUID id, TerminateProcessInstanceRequest request);

        // UC-20: get the full execution history (elements, variables, incidents, admin
        // actions)
        ProcessInstanceHistoryResponse getHistory(String environment, UUID id);

        // UC-21: override a variable of a running/suspended instance (requires
        // confirm=true)
        Map<String, Object> updateVariable(String environment, UUID id, UpdateVariableRequest request);

        // UC-22: manually move the execution token to another element (requires
        // confirm=true)
        Map<String, Object> moveToken(String environment, UUID id, MoveTokenRequest request);

        // US-015 extended: bulk-terminate matching instances. Runs sync if
        // matched<=100, else queues a background job.
        BulkTerminateResponse bulkTerminate(String environment,
                        BulkTerminateProcessInstanceRequest request);

        // Called by BulkTerminateWorker; no HTTP principal — caller supplies
        // terminatedBy explicitly.
        // Returns the count of successfully terminated instances. Each instance runs in
        // its own transaction.
        int executeBulkTerminate(UUID environmentId, List<UUID> instanceIds, String reason, UUID terminatedBy,
                        Boolean notifyActiveWorkers);

        /**
         * US-020 MR: Trả về siêu dữ liệu tóm tắt siêu nhỏ phục vụ polling trạng thái 10
         * giây.
         */
        ProcessInstanceSummaryResponse getSummary(String environment, UUID id);

        /**
         * US-019 MR: Tải về sơ đồ quy trình dạng XML gốc của phiên bản tương ứng.
         */
        String getBpmnXml(String environment, UUID id);

        /**
         * US-018: Trả về danh sách Node hợp lệ trong sơ đồ để làm đích dịch chuyển
         * Token.
         */
        List<BpmnTargetElementResponse> getMovableTargetElements(String environment, UUID id);

        /**
         * US-015 MR/S1: Xem trước số lượng thực thể sẽ bị hủy bỏ dựa trên bộ lọc.
         */
        BulkTerminatePreviewResponse previewBulkTerminate(String environment, BulkTerminatePreviewRequest request);

        /**
         * SÓNG 2 (API 8): Xuất danh sách quy trình thành luồng CSV (Streaming Body) tải
         * về trực tiếp.
         */
        StreamingResponseBody exportListCsvStream(String environment,
                        com.workflowplatform.core.processinstance.dto.BulkTerminateProcessInstanceRequest.Filter filter);

        /**
         * Thực thi lệnh hủy một thực thể quy trình duy nhất trong phạm vi một giao dịch
         * mới độc lập (REQUIRES_NEW).
         * Đảm bảo nếu một thực thể gặp lỗi, giao dịch của nó bị rollback độc lập và
         * không ảnh hưởng đến các thực thể khác trong lô.
         */
        void terminateInNewTransaction(UUID environmentId, UUID instanceId, String reason, UUID terminatedBy,
                        Boolean notifyActiveWorkers);
}
