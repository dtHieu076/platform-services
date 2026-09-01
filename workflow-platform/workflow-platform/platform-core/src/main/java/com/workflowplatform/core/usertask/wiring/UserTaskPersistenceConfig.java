package com.workflowplatform.core.usertask.wiring;

import com.workflowplatform.core.usertask.application.mapper.UserTaskDetailViewMapper;
import com.workflowplatform.core.usertask.application.mapper.UserTaskListItemViewMapper;
import com.workflowplatform.core.usertask.application.port.out.UserTaskQueryPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskRepositoryPort;
import com.workflowplatform.core.usertask.infrastructure.persistence.adapter.JpaUserTaskQueryAdapter;
import com.workflowplatform.core.usertask.infrastructure.persistence.adapter.JpaUserTaskRepositoryAdapter;
import com.workflowplatform.core.usertask.infrastructure.persistence.mapper.UserTaskJpaMapper;
import com.workflowplatform.core.usertask.infrastructure.persistence.repository.UserTaskSpringDataRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskPersistenceConfig {
    @Bean UserTaskJpaMapper userTaskJpaMapper() { return new UserTaskJpaMapper(); }
    @Bean UserTaskRepositoryPort userTaskRepositoryPort(UserTaskSpringDataRepository repository, UserTaskJpaMapper mapper) { return new JpaUserTaskRepositoryAdapter(repository, mapper); }
    @Bean UserTaskQueryPort userTaskQueryPort(UserTaskSpringDataRepository repository, UserTaskJpaMapper mapper, UserTaskListItemViewMapper listMapper, UserTaskDetailViewMapper detailMapper) { return new JpaUserTaskQueryAdapter(repository, mapper, listMapper, detailMapper); }
}
