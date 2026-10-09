package com.workflowplatform.core.backgroundjob.application.usecase;

import com.workflowplatform.core.backgroundjob.application.command.AppendBackgroundJobItemCommand;
import com.workflowplatform.core.backgroundjob.application.port.in.AppendBackgroundJobItemUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobItemRepositoryPort;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobItemView;
import com.workflowplatform.core.backgroundjob.domain.model.BackgroundJobItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class AppendBackgroundJobItemHandler implements AppendBackgroundJobItemUseCase {

  private final BackgroundJobItemRepositoryPort items;

  public BackgroundJobItemView execute(AppendBackgroundJobItemCommand input) {
    var saved =
        items.save(
            BackgroundJobItem.create(
                input.jobId(),
                input.itemKey(),
                input.status(),
                input.errorMessage(),
                input.processedAt()));
    return new BackgroundJobItemView(
        saved.id().value(),
        saved.itemKey().value(),
        saved.status().value(),
        saved.errorMessage() == null ? null : saved.errorMessage().value(),
        saved.processedAt());
  }
}
