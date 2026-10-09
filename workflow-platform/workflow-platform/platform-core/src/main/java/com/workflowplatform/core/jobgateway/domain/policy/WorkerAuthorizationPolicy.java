package com.workflowplatform.core.jobgateway.domain.policy;

import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class WorkerAuthorizationPolicy {

  public void requireAtLeastOneGrantedTopic(List<WorkerTopicGrant> grants) {
    boolean hasGrantedTopic = grants != null && grants.stream().anyMatch(WorkerTopicGrant::granted);
    if (!hasGrantedTopic) {
      throw BusinessException.of(
          ErrorCode.SERVICE_NOT_AUTHORIZED,
          "Worker không có Topic nào được cấp phép. "
              + "Kiểm tra Service Topic Permissions và trạng thái Topic.");
    }
  }
}
