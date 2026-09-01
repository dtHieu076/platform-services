package com.workflowplatform.core.usertask.wiring;

import com.workflowplatform.core.usertask.application.mapper.UserTaskDetailViewMapper;
import com.workflowplatform.core.usertask.application.mapper.UserTaskListItemViewMapper;
import com.workflowplatform.core.usertask.application.mapper.UserTaskVariableViewMapper;
import com.workflowplatform.core.usertask.domain.policy.UserTaskAssignmentPolicy;
import com.workflowplatform.core.usertask.domain.policy.UserTaskClaimPolicy;
import com.workflowplatform.core.usertask.domain.policy.UserTaskCompletionPolicy;
import com.workflowplatform.core.usertask.domain.policy.UserTaskReadScopePolicy;
import com.workflowplatform.core.usertask.domain.policy.UserTaskUnclaimPolicy;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskUseCaseConfig {
    @Bean UserTaskDetailViewMapper userTaskDetailViewMapper() { return new UserTaskDetailViewMapper(); }
    @Bean UserTaskListItemViewMapper userTaskListItemViewMapper() { return new UserTaskListItemViewMapper(); }
    @Bean UserTaskVariableViewMapper userTaskVariableViewMapper() { return new UserTaskVariableViewMapper(); }
    @Bean UserTaskAssignmentPolicy userTaskAssignmentPolicy() { return new UserTaskAssignmentPolicy(); }
    @Bean UserTaskClaimPolicy userTaskClaimPolicy() { return new UserTaskClaimPolicy(); }
    @Bean UserTaskUnclaimPolicy userTaskUnclaimPolicy() { return new UserTaskUnclaimPolicy(); }
    @Bean UserTaskCompletionPolicy userTaskCompletionPolicy() { return new UserTaskCompletionPolicy(); }
    @Bean UserTaskReadScopePolicy userTaskReadScopePolicy() { return new UserTaskReadScopePolicy(); }
    @Bean Clock userTaskClock() { return Clock.systemUTC(); }
}
