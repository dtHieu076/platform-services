package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.integration.service.ServicePermissionService;
import com.workflowplatform.core.processdefinition.integration.ServiceTopicGrantPort;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Adapter cho ServiceTopicGrantPort.
 *
 * <p>Khi deploy BPMN, mỗi Service Task được assign cho một Service và một Topic. Adapter này
 * delegate sang {@link ServicePermissionService} để grant quyền consume topic cho service tương ứng
 * — tận dụng logic đã có sẵn ở module integration (validate topic active, idempotent, audit).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ServiceTopicGrantAdapter implements ServiceTopicGrantPort {

  private final ServicePermissionService permissionService;

  @Override
  public void grantAll(UUID environmentId, List<ServiceTopicGrant> grants, UUID actorId) {
    if (environmentId == null || grants == null || grants.isEmpty()) {
      return;
    }

    for (ServiceTopicGrant grant : grants) {
      try {
        permissionService.grantTopicPermission(
            environmentId, grant.serviceId(), grant.topicId(), actorId);
      } catch (RuntimeException ex) {
        // Best-effort: log và tiếp tục grant các topic còn lại.
        // Grant fail không rollback cả deployment — deploy vẫn thành công,
        // admin có thể grant lại thủ công qua ServicePermissionController.
        log.warn(
            "service_topic_grant_failed environmentId={} serviceId={} topicId={} topicName={}"
                + " error={}",
            environmentId,
            grant.serviceId(),
            grant.topicId(),
            grant.topicName(),
            ex.getMessage());
      }
    }
  }
}
