package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.ListReferencedTopicsUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.TopicCatalogPort;
import com.workflowplatform.core.processdefinition.application.query.ListReferencedTopicsQuery;
import com.workflowplatform.core.processdefinition.application.view.ReferencedTopicView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public final class ListReferencedTopicsHandler implements ListReferencedTopicsUseCase {
  private final TopicCatalogPort topics;

  public List<ReferencedTopicView> execute(ListReferencedTopicsQuery input) {
    return topics.referencedTopics(input.processDefinitionId());
  }
}
