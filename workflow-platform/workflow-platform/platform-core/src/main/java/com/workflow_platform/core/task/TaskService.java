package com.workflow_platform.core.task;

import com.workflow_platform.core.task.dto.TaskResponse;
import java.util.List;
import java.util.UUID;

public interface TaskService {
    List<TaskResponse> queryTasks(List<String> status, UUID topicId, String topicName, UUID processDefinitionId, UUID processInstanceId, UUID lockedByServiceId, String createdAfter, String createdBefore, String sortBy, String sortDir, int page, int pageSize);
}