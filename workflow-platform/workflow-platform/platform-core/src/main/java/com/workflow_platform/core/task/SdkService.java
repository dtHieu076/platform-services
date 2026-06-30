package com.workflow_platform.core.task;

import com.workflow_platform.core.task.dto.*;
import java.util.List;

public interface SdkService {
    RegisterWorkerResponse registerWorker(RegisterWorkerRequest request);

    FetchTasksResponse fetchTasks(String workerId, List<String> topicNames, Integer maxJobs, Integer lockDurationMs,
            Integer longPollMs);

    void completeTask(String taskId, CompleteTaskRequest request);

    void failTask(String taskId, FailTaskRequest request);

    void throwBpmnError(String taskId, ThrowBpmnErrorRequest request);

    HeartbeatResponse heartbeat(HeartbeatRequest request);
}