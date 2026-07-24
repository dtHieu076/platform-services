package com.reportplatform.core.job.application.port.in;

import com.reportplatform.core.job.application.command.DiscardDeadLetterCommand;
import com.reportplatform.core.job.application.command.RequeueDeadLetterCommand;
import com.reportplatform.core.job.application.query.ListDeadLettersQuery;
import com.reportplatform.core.job.application.view.DeadLetterView;
import com.reportplatform.core.job.application.view.PageView;

/**
 * Gộp thao tác dead-letter (requeue / discard / list) vào 1 use case interface
 * để giảm số bean; impl vẫn là 1 class POJO.
 */
public interface ManageDeadLetterUseCase {
    DeadLetterView requeue(RequeueDeadLetterCommand command);
    void discard(DiscardDeadLetterCommand command);
    PageView<DeadLetterView> list(ListDeadLettersQuery query);
}
