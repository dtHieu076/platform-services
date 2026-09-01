package com.workflowplatform.core.usertask.wiring;

import com.workflowplatform.core.usertask.application.mapper.UserTaskDetailViewMapper;
import com.workflowplatform.core.usertask.application.port.in.AssignUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.in.ClaimUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.in.CompleteUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.in.GetUserTaskByIdUseCase;
import com.workflowplatform.core.usertask.application.port.in.ListUserTasksUseCase;
import com.workflowplatform.core.usertask.application.port.in.LookupUserTasksUseCase;
import com.workflowplatform.core.usertask.application.port.in.SyncUserTaskRecordUseCase;
import com.workflowplatform.core.usertask.application.port.in.UnclaimUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.out.CurrentUserTaskActorPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskAuditPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskQueryPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskRepositoryPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskScopeAuthorizationPort;
import com.workflowplatform.core.usertask.application.port.out.ZeebeUserTaskCommandPort;
import com.workflowplatform.core.usertask.application.usecase.AssignUserTaskHandler;
import com.workflowplatform.core.usertask.application.usecase.ClaimUserTaskHandler;
import com.workflowplatform.core.usertask.application.usecase.CompleteUserTaskHandler;
import com.workflowplatform.core.usertask.application.usecase.GetUserTaskByIdHandler;
import com.workflowplatform.core.usertask.application.usecase.ListUserTasksHandler;
import com.workflowplatform.core.usertask.application.usecase.LookupUserTasksHandler;
import com.workflowplatform.core.usertask.application.usecase.SyncUserTaskRecordHandler;
import com.workflowplatform.core.usertask.application.usecase.UnclaimUserTaskHandler;
import com.workflowplatform.core.usertask.domain.policy.UserTaskAssignmentPolicy;
import com.workflowplatform.core.usertask.domain.policy.UserTaskClaimPolicy;
import com.workflowplatform.core.usertask.domain.policy.UserTaskCompletionPolicy;
import com.workflowplatform.core.usertask.domain.policy.UserTaskUnclaimPolicy;
import com.workflowplatform.core.usertask.infrastructure.transaction.TransactionalAssignUserTaskUseCase;
import com.workflowplatform.core.usertask.infrastructure.transaction.TransactionalClaimUserTaskUseCase;
import com.workflowplatform.core.usertask.infrastructure.transaction.TransactionalCompleteUserTaskUseCase;
import com.workflowplatform.core.usertask.infrastructure.transaction.TransactionalGetUserTaskByIdUseCase;
import com.workflowplatform.core.usertask.infrastructure.transaction.TransactionalListUserTasksUseCase;
import com.workflowplatform.core.usertask.infrastructure.transaction.TransactionalLookupUserTasksUseCase;
import com.workflowplatform.core.usertask.infrastructure.transaction.TransactionalSyncUserTaskRecordUseCase;
import com.workflowplatform.core.usertask.infrastructure.transaction.TransactionalUnclaimUserTaskUseCase;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskTransactionConfig {
    @Bean ListUserTasksUseCase listUserTasksUseCase(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization, UserTaskQueryPort tasks) { return new TransactionalListUserTasksUseCase(new ListUserTasksHandler(environments, currentActor, authorization, tasks)); }
    @Bean GetUserTaskByIdUseCase getUserTaskByIdUseCase(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization, UserTaskQueryPort tasks) { return new TransactionalGetUserTaskByIdUseCase(new GetUserTaskByIdHandler(environments, currentActor, authorization, tasks)); }
    @Bean LookupUserTasksUseCase lookupUserTasksUseCase(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization, UserTaskQueryPort tasks) { return new TransactionalLookupUserTasksUseCase(new LookupUserTasksHandler(environments, currentActor, authorization, tasks)); }
    @Bean AssignUserTaskUseCase assignUserTaskUseCase(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization, UserTaskRepositoryPort repository, ZeebeUserTaskCommandPort zeebe, UserTaskAuditPort audit, UserTaskAssignmentPolicy policy, UserTaskDetailViewMapper mapper, Clock userTaskClock) { return new TransactionalAssignUserTaskUseCase(new AssignUserTaskHandler(environments, currentActor, authorization, repository, zeebe, audit, policy, mapper, userTaskClock)); }
    @Bean ClaimUserTaskUseCase claimUserTaskUseCase(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization, UserTaskRepositoryPort repository, ZeebeUserTaskCommandPort zeebe, UserTaskAuditPort audit, UserTaskClaimPolicy policy, UserTaskDetailViewMapper mapper, Clock userTaskClock) { return new TransactionalClaimUserTaskUseCase(new ClaimUserTaskHandler(environments, currentActor, authorization, repository, zeebe, audit, policy, mapper, userTaskClock)); }
    @Bean UnclaimUserTaskUseCase unclaimUserTaskUseCase(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization, UserTaskRepositoryPort repository, ZeebeUserTaskCommandPort zeebe, UserTaskAuditPort audit, UserTaskUnclaimPolicy policy, UserTaskDetailViewMapper mapper) { return new TransactionalUnclaimUserTaskUseCase(new UnclaimUserTaskHandler(environments, currentActor, authorization, repository, zeebe, audit, policy, mapper)); }
    @Bean CompleteUserTaskUseCase completeUserTaskUseCase(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization, UserTaskRepositoryPort repository, ZeebeUserTaskCommandPort zeebe, UserTaskAuditPort audit, UserTaskCompletionPolicy policy, UserTaskDetailViewMapper mapper, Clock userTaskClock) { return new TransactionalCompleteUserTaskUseCase(new CompleteUserTaskHandler(environments, currentActor, authorization, repository, zeebe, audit, policy, mapper, userTaskClock)); }
    @Bean SyncUserTaskRecordUseCase syncUserTaskRecordUseCase(UserTaskEnvironmentPort environments, UserTaskRepositoryPort repository, UserTaskAuditPort audit, UserTaskDetailViewMapper mapper) { return new TransactionalSyncUserTaskRecordUseCase(new SyncUserTaskRecordHandler(environments, repository, audit, mapper)); }
}
