package com.workflowplatform.core.backgroundjob.wiring;

import com.workflowplatform.core.backgroundjob.application.port.in.*; import com.workflowplatform.core.backgroundjob.application.port.out.*; import com.workflowplatform.core.backgroundjob.application.usecase.*; import com.workflowplatform.core.backgroundjob.infrastructure.transaction.*; import org.springframework.context.annotation.*;

@Configuration public class BackgroundJobTransactionConfig {
 @Bean ListBackgroundJobsUseCase listBackgroundJobsUseCase(BackgroundJobQueryPort q){return new TransactionalListBackgroundJobsUseCase(new ListBackgroundJobsHandler(q));} @Bean AppendBackgroundJobItemUseCase appendBackgroundJobItemUseCase(BackgroundJobItemRepositoryPort r){return new TransactionalAppendBackgroundJobItemUseCase(new AppendBackgroundJobItemHandler(r));} @Bean UpdateBackgroundJobProgressUseCase updateBackgroundJobProgressUseCase(BackgroundJobProgressPort p, BackgroundJobQueryPort q){return new TransactionalUpdateBackgroundJobProgressUseCase(new UpdateBackgroundJobProgressHandler(p,q));}
}
