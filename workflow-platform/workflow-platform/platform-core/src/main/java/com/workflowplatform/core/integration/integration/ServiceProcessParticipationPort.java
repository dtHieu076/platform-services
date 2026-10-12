package com.workflowplatform.core.integration.integration;

import com.workflowplatform.core.integration.dto.response.ServiceProcessReferenceResponse;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ServiceProcessParticipationPort {

  List<ServiceProcessReferenceResponse> findLatestReferences(
      UUID environmentId, Collection<UUID> topicIds);

  /**
   * Trả TẤT CẢ reference (process, topic, serviceTask) của các process cho trước.
   *
   * <p>Dùng cho grouped view: sau khi biết service đang tham gia process nào, cần load toàn bộ
   * topic của process đó để render split view kèm trạng thái granted.
   */
  List<ServiceProcessReferenceResponse> findAllReferencesForProcesses(
      UUID environmentId, Collection<UUID> processDefinitionIds);

  /**
   * Trả về TẤT CẢ reference của các process active trong environment (latest version).
   *
   * <p>Dùng cho grouped view: FE cần thấy toàn bộ process để user chọn và cấp quyền, kể cả process
   * mà service chưa từng tham gia.
   */
  List<ServiceProcessReferenceResponse> findAllLatestReferencesInEnvironment(UUID environmentId);
}
