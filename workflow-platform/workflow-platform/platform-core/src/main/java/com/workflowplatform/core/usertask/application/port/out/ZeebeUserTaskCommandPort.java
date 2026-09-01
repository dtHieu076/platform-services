package com.workflowplatform.core.usertask.application.port.out;

import java.util.Map;

public interface ZeebeUserTaskCommandPort {
    void assign(Long zeebeUserTaskKey, String assignee);
    void claim(Long zeebeUserTaskKey, String assignee);
    void unclaim(Long zeebeUserTaskKey);
    void complete(Long zeebeUserTaskKey, Map<String, Object> variables, String action);
}
