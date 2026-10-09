package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.ListTagsMasterUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.TagMasterRepositoryPort;
import com.workflowplatform.core.processdefinition.application.query.ListTagsMasterQuery;
import com.workflowplatform.core.processdefinition.application.view.TagMasterView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public final class ListTagsMasterHandler implements ListTagsMasterUseCase {
  private final TagMasterRepositoryPort tags;

  public List<TagMasterView> execute(ListTagsMasterQuery input) {
    return tags.list(input.search(), input.limit());
  }
}
