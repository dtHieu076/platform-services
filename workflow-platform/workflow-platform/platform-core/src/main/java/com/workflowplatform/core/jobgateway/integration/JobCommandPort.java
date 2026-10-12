package com.workflowplatform.core.jobgateway.integration;

import com.workflowplatform.core.jobgateway.domain.model.JobGatewayCommandResult;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import java.util.Map;

/**
 * Unary command port tới workflow engine.
 *
 * <p>Chỉ chứa các lệnh một chiều (complete / fail / throwBpmnError). Việc fetch job đã chuyển sang
 * {@link JobStreamPort} — broker push job qua server-side streaming RPC.
 */
public interface JobCommandPort {

  JobGatewayCommandResult complete(JobKey jobKey, Map<String, Object> variables);

  JobGatewayCommandResult fail(
      JobKey jobKey, String errorMessage, String errorDetails, RetryBackoff retryBackoff);

  JobGatewayCommandResult throwBpmnError(
      JobKey jobKey, String errorCode, String errorMessage, Map<String, Object> variables);
}
