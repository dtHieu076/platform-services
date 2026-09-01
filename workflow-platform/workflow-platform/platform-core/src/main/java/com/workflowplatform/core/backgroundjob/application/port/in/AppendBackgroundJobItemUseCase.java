package com.workflowplatform.core.backgroundjob.application.port.in;

import com.workflowplatform.core.backgroundjob.application.command.AppendBackgroundJobItemCommand;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobItemView;

public interface AppendBackgroundJobItemUseCase {
    BackgroundJobItemView execute(AppendBackgroundJobItemCommand input);
}
