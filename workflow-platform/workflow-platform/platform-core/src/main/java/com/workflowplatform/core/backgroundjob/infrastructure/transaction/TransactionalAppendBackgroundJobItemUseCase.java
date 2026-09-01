package com.workflowplatform.core.backgroundjob.infrastructure.transaction;

import com.workflowplatform.core.backgroundjob.application.command.AppendBackgroundJobItemCommand;
import com.workflowplatform.core.backgroundjob.application.port.in.AppendBackgroundJobItemUseCase;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobItemView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalAppendBackgroundJobItemUseCase implements AppendBackgroundJobItemUseCase { private final AppendBackgroundJobItemUseCase delegate; public TransactionalAppendBackgroundJobItemUseCase(AppendBackgroundJobItemUseCase delegate){this.delegate=delegate;} @Transactional public BackgroundJobItemView execute(AppendBackgroundJobItemCommand input){return delegate.execute(input);} }
