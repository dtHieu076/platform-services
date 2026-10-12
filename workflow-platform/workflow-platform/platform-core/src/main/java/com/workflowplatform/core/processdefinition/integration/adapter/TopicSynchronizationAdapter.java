package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.integration.BpmnParserPort;
import com.workflowplatform.core.processdefinition.integration.ProcessTopicPort;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Placeholder — trả về list rỗng, đồng bộ với pattern của các adapter khác như TopicCatalogAdapter,
 * ProcessInstanceBulkActionAdapter. TODO: implement thật khi cần test deploy BPMN.
 */
@Component
public class TopicSynchronizationAdapter implements ProcessTopicPort {

  @Override
  public List<ProcessTopicReference> synchronize(
      UUID environmentId,
      UUID processDefinitionId,
      UUID processDefinitionVersionId,
      List<BpmnParserPort.ParsedServiceTask> serviceTasks,
      Instant createdAt) {
    return List.of();
  }
}
