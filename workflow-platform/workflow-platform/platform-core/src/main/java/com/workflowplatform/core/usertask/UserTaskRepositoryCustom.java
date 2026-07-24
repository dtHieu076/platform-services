package com.workflowplatform.core.usertask;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.UUID;

public interface UserTaskRepositoryCustom {

    Page<UserTaskEntity> searchUserTasks(
            UUID environmentId,
            String assignee,
            String candidateGroup,
            List<String> states,
            UUID processInstanceId,
            String bpmnProcessId,
            String bpmnElementId,
            Pageable pageable
    );
}